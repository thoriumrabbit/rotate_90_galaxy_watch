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
private const val WHITE_SOFT = 0xE6FFFFFF.toInt()   // chữ phụ
private const val BUTTON_BG = 0x40FFFFFF            // nút trắng trong suốt trên nền gradient

/** Kích thước cho từng loại tile. */
data class TileStyle(
    val buttonDp: Float,   // đường kính nút tròn
    val iconRatio: Float,  // icon / nút
    val titleSp: Float,    // chữ trạng thái
    val hintSp: Float,     // chữ hướng dẫn
    val gapDp: Float,
)

private enum class State { NORMAL, ROTATED, NO_PERMISSION }

open class RotateTileService : TileService() {

    /** true = tile nửa màn hình (2x1) của One UI 8 Watch */
    protected open val half: Boolean = false

    /** Hình nền: "" = toàn màn hình (màn tròn tự cắt), "_half" = viên thuốc, "_square" = vuông bo góc */
    protected open val bgShape: String = ""

    protected open val style = TileStyle(
        buttonDp = 124f, iconRatio = 0.86f, titleSp = 19f, hintSp = 16f, gapDp = 10f
    )

    override fun onTileRequest(
        requestParams: RequestBuilders.TileRequest
    ): ListenableFuture<TileBuilders.Tile> {
        // Chạm vào tile -> hệ thống gọi lại hàm này với lastClickableId = CLICK_ID.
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

    // ---------------------------------------------------------------- trạng thái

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

    // Chạm -> mở thẳng ToggleActivity (màn hình ẩn) để xoay NGAY,
    // không phải chờ hệ thống gọi lại tile như LoadAction (gây lag).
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

    /** Nền gradient phủ kín + nội dung ở trên. Chạm vào đâu cũng được. */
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

    // ---------------------------------------------------------------- bố cục

    /** Tile toàn màn hình / 2x2: trạng thái - nút tròn lớn - hướng dẫn. */
    private fun fullLayout(): LayoutElementBuilders.LayoutElement {
        val s = state()
        val title = when (s) {
            State.NO_PERMISSION -> "THIẾU QUYỀN"
            State.ROTATED -> "ĐANG XOAY 90°"
            State.NORMAL -> "BÌNH THƯỜNG"
        }
        val hint = when (s) {
            State.NO_PERMISSION -> "Chạy lại cai-dat.bat"
            State.ROTATED -> "Chạm để quay về"
            State.NORMAL -> "Chạm để xoay"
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

    /** Tile nửa màn hình (2x1): [nút]  Xoay màn hình / trạng thái */
    private fun halfLayout(): LayoutElementBuilders.LayoutElement {
        val s = state()
        val status = when (s) {
            State.NO_PERMISSION -> "Thiếu quyền"
            State.ROTATED -> "Đang xoay 90°"
            State.NORMAL -> "Bình thường"
        }
        val texts = LayoutElementBuilders.Column.Builder()
            .setHorizontalAlignment(LayoutElementBuilders.HORIZONTAL_ALIGN_START)
            .addContent(text("Xoay màn hình", 14f, WHITE, bold = true, maxLines = 2))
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

/** Tile nửa màn hình (2x1) cho One UI 8 Watch. */
class RotateTileHalfService : RotateTileService() {
    override val half: Boolean = true
    override val bgShape: String = "_half"
}

/** Tile lớn kiểu Samsung (2x2) cho One UI 8 Watch - ghép nhóm được. */
class RotateTileSquareService : RotateTileService() {
    override val bgShape: String = "_square"
    override val style = TileStyle(
        buttonDp = 94f, iconRatio = 0.86f, titleSp = 16f, hintSp = 14f, gapDp = 6f
    )
}

/** Làm mới mọi tile của app (gọi sau mỗi lần xoay, dù xoay bằng cách nào). */
fun refreshAllTiles(ctx: Context) {
    val u = TileService.getUpdater(ctx)
    listOf(
        RotateTileService::class.java,
        RotateTileHalfService::class.java,
        RotateTileSquareService::class.java,
    ).forEach { runCatching { u.requestUpdate(it) } }
}
