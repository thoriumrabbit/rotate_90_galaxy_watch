package com.hung.rotatetile

import android.content.Context
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

private const val CLICK_ID = "toggle"
private const val IMG_ROTATE = "rotate"
private const val BG_NORMAL = "bg_normal"
private const val BG_ROTATED = "bg_rotated"
private const val BG_NOPERM = "bg_noperm"
private const val RES_VERSION = "5"

private const val WHITE = 0xFFFFFFFF.toInt()
private const val WHITE_SOFT = 0xE6FFFFFF.toInt()   // secondary text
private const val BUTTON_BG = 0x40FFFFFF            // translucent white button on the gradient

/** Sizes for each tile type. */
data class TileStyle(
    val buttonDp: Float,   // round button diameter
    val iconRatio: Float,  // icon / button
    val titleSp: Float,    // status text
    val hintSp: Float,     // hint text
    val gapDp: Float,
)

private enum class State { NORMAL, ROTATED, NO_PERMISSION }

open class RotateTileService : TileService() {

    /** true = half-screen (2x1) tile on One UI 8 Watch */
    protected open val half: Boolean = false

    /** Background: "" = full screen (clipped by the round display), "_half" = pill, "_square" = rounded square */
    protected open val bgShape: String = ""

    protected open val style = TileStyle(
        buttonDp = 124f, iconRatio = 0.86f, titleSp = 19f, hintSp = 16f, gapDp = 10f
    )

    override fun onTileRequest(
        requestParams: RequestBuilders.TileRequest
    ): ListenableFuture<TileBuilders.Tile> {
        // Tapping the tile -> the system calls this again with lastClickableId = CLICK_ID.
        if (requestParams.currentState.lastClickableId == CLICK_ID) {
            Rotation.toggle(this)
        }
        val root = if (half) halfLayout() else fullLayout()
        val tile = TileBuilders.Tile.Builder()
            .setResourcesVersion(RES_VERSION)
            .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(root))
            .build()
        return Futures.immediateFuture(tile)
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest
    ): ListenableFuture<ResourceBuilders.Resources> =
        Futures.immediateFuture(
            ResourceBuilders.Resources.Builder()
                .setVersion(RES_VERSION)
                .addIdToImageMapping(IMG_ROTATE, image(R.drawable.ic_tile_rotate))
                .addIdToImageMapping(BG_NORMAL, image(bgRes(State.NORMAL)))
                .addIdToImageMapping(BG_ROTATED, image(bgRes(State.ROTATED)))
                .addIdToImageMapping(BG_NOPERM, image(bgRes(State.NO_PERMISSION)))
                .build()
        )

    private fun bgRes(st: State): Int = when (bgShape) {
        "_half" -> when (st) {
            State.NORMAL -> R.drawable.tile_bg_normal_half
            State.ROTATED -> R.drawable.tile_bg_rotated_half
            State.NO_PERMISSION -> R.drawable.tile_bg_noperm_half
        }
        "_square" -> when (st) {
            State.NORMAL -> R.drawable.tile_bg_normal_square
            State.ROTATED -> R.drawable.tile_bg_rotated_square
            State.NO_PERMISSION -> R.drawable.tile_bg_noperm_square
        }
        else -> when (st) {
            State.NORMAL -> R.drawable.tile_bg_normal
            State.ROTATED -> R.drawable.tile_bg_rotated
            State.NO_PERMISSION -> R.drawable.tile_bg_noperm
        }
    }

    private fun image(resId: Int) =
        ResourceBuilders.ImageResource.Builder()
            .setAndroidResourceByResId(
                ResourceBuilders.AndroidImageResourceByResId.Builder().setResourceId(resId).build()
            )
            .build()

    // ---------------------------------------------------------------- state

    private fun state(): State = when {
        !Rotation.canWrite(this) -> State.NO_PERMISSION
        Rotation.isRotated(this) -> State.ROTATED
        else -> State.NORMAL
    }

    private fun bgFor(s: State) = when (s) {
        State.NORMAL -> BG_NORMAL
        State.ROTATED -> BG_ROTATED
        State.NO_PERMISSION -> BG_NOPERM
    }

    // Tap -> launch ToggleActivity (invisible) to rotate IMMEDIATELY,
    // instead of waiting for the system to re-request the tile like LoadAction (laggy).
    private fun clickable() = ModifiersBuilders.Clickable.Builder()
        .setId(CLICK_ID)
        .setOnClick(
            ActionBuilders.LaunchAction.Builder()
                .setAndroidActivity(
                    ActionBuilders.AndroidActivity.Builder()
                        .setPackageName(packageName)
                        .setClassName(ToggleActivity::class.java.name)
                        .build()
                ).build()
        )
        .build()

    /** Full-bleed gradient background + content on top. The whole tile is tappable. */
    private fun withGradient(
        s: State,
        content: LayoutElementBuilders.LayoutElement,
        alignStart: Boolean = false,
        padding: ModifiersBuilders.Padding? = null,
    ): LayoutElementBuilders.LayoutElement {
        val bg = LayoutElementBuilders.Image.Builder()
            .setResourceId(bgFor(s))
            .setWidth(expand())
            .setHeight(expand())
            .setContentScaleMode(LayoutElementBuilders.CONTENT_SCALE_MODE_FILL_BOUNDS)
            .build()

        val contentBox = LayoutElementBuilders.Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .apply {
                if (alignStart) setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_START)
                if (padding != null) setModifiers(
                    ModifiersBuilders.Modifiers.Builder().setPadding(padding).build()
                )
            }
            .addContent(content)
            .build()

        return LayoutElementBuilders.Box.Builder()
            .setWidth(expand())
            .setHeight(expand())
            .setModifiers(ModifiersBuilders.Modifiers.Builder().setClickable(clickable()).build())
            .addContent(bg)
            .addContent(contentBox)
            .build()
    }

    private fun roundButton(sizeDp: Float, iconRatio: Float) =
        LayoutElementBuilders.Box.Builder()
            .setWidth(dp(sizeDp))
            .setHeight(dp(sizeDp))
            .setModifiers(
                ModifiersBuilders.Modifiers.Builder()
                    .setBackground(
                        ModifiersBuilders.Background.Builder()
                            .setColor(argb(BUTTON_BG))
                            .setCorner(ModifiersBuilders.Corner.Builder().setRadius(dp(sizeDp / 2)).build())
                            .build()
                    )
                    .build()
            )
            .addContent(
                LayoutElementBuilders.Image.Builder()
                    .setResourceId(IMG_ROTATE)
                    .setWidth(dp(sizeDp * iconRatio))
                    .setHeight(dp(sizeDp * iconRatio))
                    .build()
            )
            .build()

    // ---------------------------------------------------------------- layout

    /** Full-screen / 2x2 tile: status - big round button - hint. */
    private fun fullLayout(): LayoutElementBuilders.LayoutElement {
        val s = state()
        val title = when (s) {
            State.NO_PERMISSION -> getString(R.string.title_no_permission)
            State.ROTATED -> getString(R.string.title_rotated)
            State.NORMAL -> getString(R.string.title_normal)
        }
        val hint = when (s) {
            State.NO_PERMISSION -> getString(R.string.hint_no_permission)
            State.ROTATED -> getString(R.string.hint_rotated)
            State.NORMAL -> getString(R.string.hint_normal)
        }
        val column = LayoutElementBuilders.Column.Builder()
            .addContent(text(title, style.titleSp, WHITE, bold = true))
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(style.gapDp)).build())
            .addContent(roundButton(style.buttonDp, style.iconRatio))
            .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(style.gapDp)).build())
            .addContent(text(hint, style.hintSp, WHITE_SOFT, bold = false))
            .build()
        return withGradient(s, column)
    }

    /** Half-screen (2x1) tile: [button]  app name / status */
    private fun halfLayout(): LayoutElementBuilders.LayoutElement {
        val s = state()
        val status = when (s) {
            State.NO_PERMISSION -> getString(R.string.status_no_permission)
            State.ROTATED -> getString(R.string.status_rotated)
            State.NORMAL -> getString(R.string.status_normal)
        }
        val texts = LayoutElementBuilders.Column.Builder()
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_START)
            .addContent(text(getString(R.string.app_name), 14f, WHITE, bold = true, maxLines = 2))
            .addContent(text(status, 13f, WHITE_SOFT, bold = false))
            .build()
        val row = LayoutElementBuilders.Row.Builder()
            .setVerticalAlignment(LayoutElementBuilders.VERTICAL_ALIGN_CENTER)
            .addContent(roundButton(50f, 0.86f))
            .addContent(LayoutElementBuilders.Spacer.Builder().setWidth(dp(8f)).build())
            .addContent(texts)
            .build()
        return withGradient(
            s, row, alignStart = true,
            padding = ModifiersBuilders.Padding.Builder().setStart(dp(10f)).setEnd(dp(6f)).build()
        )
    }

    private fun text(s: String, size: Float, color: Int, bold: Boolean, maxLines: Int = 1) =
        LayoutElementBuilders.Text.Builder()
            .setText(s)
            .setMaxLines(maxLines)
            .setMultilineAlignment(LayoutElementBuilders.TEXT_ALIGN_START)
            .setFontStyle(
                LayoutElementBuilders.FontStyle.Builder()
                    .setSize(sp(size))
                    .setColor(argb(color))
                    .setWeight(
                        if (bold) LayoutElementBuilders.FONT_WEIGHT_BOLD
                        else LayoutElementBuilders.FONT_WEIGHT_NORMAL
                    )
                    .setVariant(if (bold) LayoutElementBuilders.FONT_VARIANT_TITLE else LayoutElementBuilders.FONT_VARIANT_BODY)
                    .setPreferredFontFamilies("sec", "samsungone", "sans-serif")
                    .build()
            )
            .build()
}

/** Half-screen (2x1) tile for One UI 8 Watch. */
class RotateTileHalfService : RotateTileService() {
    override val half: Boolean = true
    override val bgShape: String = "_half"
}

/** Large Samsung-style (2x2) tile for One UI 8 Watch - can be grouped. */
class RotateTileSquareService : RotateTileService() {
    override val bgShape: String = "_square"
    override val style = TileStyle(
        buttonDp = 94f, iconRatio = 0.86f, titleSp = 16f, hintSp = 14f, gapDp = 6f
    )
}

/** Refresh all of the app's tiles (called after every rotation, however it was triggered). */
fun refreshAllTiles(ctx: Context) {
    val u = TileService.getUpdater(ctx)
    listOf(
        RotateTileService::class.java,
        RotateTileHalfService::class.java,
        RotateTileSquareService::class.java,
    ).forEach { runCatching { u.requestUpdate(it) } }
}
