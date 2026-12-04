package com.hung.compass

import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DimensionBuilders.degrees
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.DimensionBuilders.sp
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.tiles.EventBuilders
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture

/**
 * Compass tile. Third-party tiles can NOT update continuously from sensors,
 * so the tile reads the heading each time you swipe to it and places N/E/S/W around the edge.
 * Tap to open the Compass app (live).
 */
class CompassTileService : TileService() {

    @Suppress("DEPRECATION")
    override fun onTileEnterEvent(requestParams: EventBuilders.TileEnterEvent) {
        getUpdater(this).requestUpdate(CompassTileService::class.java)
    }

    override fun onTileRequest(req: RequestBuilders.TileRequest): ListenableFuture<TileBuilders.Tile> {
        val f = SettableFuture.create<TileBuilders.Tile>()
        Heading.oneShot(this, 700) { r ->
            f.set(
                TileBuilders.Tile.Builder()
                    .setResourcesVersion("2")
                    .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(layout(r?.azimuth ?: Float.NaN)))
                    .build()
            )
        }
        return f
    }

    override fun onTileResourcesRequest(req: RequestBuilders.ResourcesRequest): ListenableFuture<ResourceBuilders.Resources> {
        val f = SettableFuture.create<ResourceBuilders.Resources>()
        f.set(ResourceBuilders.Resources.Builder().setVersion("2").build())
        return f
    }

    private fun layout(az: Float): LayoutElementBuilders.LayoutElement {
        val open = ActionBuilders.LaunchAction.Builder()
            .setAndroidActivity(
                ActionBuilders.AndroidActivity.Builder()
                    .setPackageName(packageName)
                    .setClassName(CompassActivity::class.java.name)
                    .build()
            ).build()
        val click = ModifiersBuilders.Clickable.Builder().setId("open").setOnClick(open).build()
        val h = if (az.isNaN()) 0f else az

        val root = LayoutElementBuilders.Box.Builder()
            .setWidth(expand()).setHeight(expand())
            .setModifiers(ModifiersBuilders.Modifiers.Builder().setClickable(click).build())

        // faint background ring
        root.addContent(
            LayoutElementBuilders.Arc.Builder()
                .addContent(
                    LayoutElementBuilders.ArcLine.Builder()
                        .setLength(degrees(360f)).setThickness(dp(30f))
                        .setColor(argb(0xFF0E1622.toInt())).build()
                ).build()
        )
        // N / E / S / W placed at their real directions around the edge
        val marks = listOf(0f to "N", 90f to "E", 180f to "S", 270f to "W")
        for ((deg, s) in marks) {
            val color = when (s) { "N" -> 0xFFFF3D2E.toInt(); "S" -> 0xFF29B6F6.toInt(); else -> 0xFFFFFFFF.toInt() }
            root.addContent(
                LayoutElementBuilders.Arc.Builder()
                    .setAnchorAngle(degrees(deg - h))
                    .setAnchorType(LayoutElementBuilders.ARC_ANCHOR_CENTER)
                    .addContent(
                        LayoutElementBuilders.ArcText.Builder().setText(s)
                            .setFontStyle(font(20f, color, true)).build()
                    ).build()
            )
        }
        // fixed orange mark at the top = direction you're facing
        root.addContent(
            LayoutElementBuilders.Arc.Builder()
                .setAnchorAngle(degrees(0f))
                .setAnchorType(LayoutElementBuilders.ARC_ANCHOR_CENTER)
                .addContent(
                    LayoutElementBuilders.ArcLine.Builder()
                        .setLength(degrees(6f)).setThickness(dp(30f))
                        .setColor(argb(0xAAFF6D2D.toInt())).build()
                ).build()
        )
        // centre: direction + degrees
        root.addContent(
            LayoutElementBuilders.Column.Builder()
                .addContent(text(if (az.isNaN()) "" else Heading.label(az), 22f, 0xFFFFFFFF.toInt(), false))
                .addContent(text(Heading.text(az), 44f, 0xFFFFFFFF.toInt(), true))
                .addContent(LayoutElementBuilders.Spacer.Builder().setHeight(dp(4f)).build())
                .addContent(text(getString(R.string.tap_to_open), 13f, 0xFFBDBDBD.toInt(), false))
                .build()
        )
        return root.build()
    }

    private fun font(size: Float, color: Int, bold: Boolean) =
        LayoutElementBuilders.FontStyle.Builder().setSize(sp(size)).setColor(argb(color))
            .setWeight(if (bold) LayoutElementBuilders.FONT_WEIGHT_BOLD else LayoutElementBuilders.FONT_WEIGHT_NORMAL)
                    .setVariant(if (bold) LayoutElementBuilders.FONT_VARIANT_TITLE else LayoutElementBuilders.FONT_VARIANT_BODY)
                    .setPreferredFontFamilies("sec", "samsungone", "sans-serif")
            .build()

    private fun text(s: String, size: Float, color: Int, bold: Boolean) =
        LayoutElementBuilders.Text.Builder().setText(s).setMaxLines(1).setFontStyle(font(size, color, bold)).build()
}
