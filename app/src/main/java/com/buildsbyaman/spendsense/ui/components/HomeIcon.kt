package com.buildsbyaman.spendsense.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke

internal enum class HomeGlyph {
    Home, History, Wallet, Profile, Add, Income, Expense, Transfer, Categories, Analytics,
    Budget, Subscriptions, Chevron, Back, Bank, Card, Phone, More, Edit, Delete, Calendar, Backspace,
    Utensils, ShoppingBag, Car, Receipt, Medical, Play, Briefcase, Gift,
    Money, Appearance, Palette, RefreshRate, Bell, Download, Database, Lock, Help, Shield, Compass, Check, Camera, Filter,
    DragHandle, Reorder, ChevronUp, ChevronDown, ChevronLeft, LineChart, Eye, EyeOff
}

@Composable
internal fun HomeIcon(glyph: HomeGlyph, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawHomeGlyph(glyph, color)
    }
}

@Composable
internal fun HomeIcon(glyph: HomeGlyph, colorProvider: () -> Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawHomeGlyph(glyph, colorProvider())
    }
}

private fun DrawScope.drawHomeGlyph(glyph: HomeGlyph, color: Color) {
    val unit = size.minDimension / 24f
    val stroke = Stroke(1.65f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun point(x: Number, y: Number) = Offset(x.toFloat() * unit, y.toFloat() * unit)
    fun line(x: Number, y: Number, endX: Number, endY: Number) {
        drawLine(color, point(x, y), point(endX, endY), stroke.width, StrokeCap.Round)
    }
    fun rect(left: Number, top: Number, right: Number, bottom: Number, radius: Number) {
        val origin = point(left, top)
        val end = point(right, bottom)
        drawRoundRect(
            color,
            origin,
            Size(end.x - origin.x, end.y - origin.y),
            CornerRadius(radius.toFloat() * unit),
            style = stroke,
        )
    }
    fun path(vararg points: Pair<Number, Number>) {
        drawPath(
            Path().apply {
                moveTo(point(points[0].first, points[0].second).x, point(points[0].first, points[0].second).y)
                for ((x, y) in points.drop(1)) lineTo(x.toFloat() * unit, y.toFloat() * unit)
            },
            color,
            style = stroke,
        )
    }
    when (glyph) {
        HomeGlyph.Money -> {
            rect(2, 5, 22, 19, 3)
            drawCircle(color, 3 * unit, point(12, 12), style = stroke)
            line(5, 12, 6, 12)
            line(18, 12, 19, 12)
        }
        HomeGlyph.Appearance -> {
            drawPath(
                Path().apply {
                    moveTo(9 * unit, 4 * unit)
                    cubicTo(1 * unit, 7 * unit, 2 * unit, 21 * unit, 11 * unit, 21 * unit)
                    quadraticTo(17 * unit, 21 * unit, 19 * unit, 15 * unit)
                    quadraticTo(7 * unit, 16 * unit, 9 * unit, 4 * unit)
                },
                color,
                style = stroke,
            )
            line(15, 4, 15, 7)
            line(13.5, 5.5, 16.5, 5.5)
            drawCircle(color, unit, point(20, 9))
        }
        HomeGlyph.Palette -> {
            drawCircle(color, 5.2f * unit, point(9.5, 11.5), style = stroke)
            drawCircle(color, 5.2f * unit, point(14.5, 12.5), style = stroke)
        }
        HomeGlyph.RefreshRate -> {
            drawArc(color, 150f, 240f, false, point(3.5, 4.5), Size(17 * unit, 17 * unit), style = stroke)
            drawCircle(color, 1.35f * unit, point(12, 13.5))
            line(12, 13.5, 16.6, 8.9)
            line(7.5, 18.5, 16.5, 18.5)
        }
        HomeGlyph.Bell -> {
            drawPath(
                Path().apply {
                    moveTo(4 * unit, 17 * unit)
                    cubicTo(6 * unit, 15 * unit, 5 * unit, 12 * unit, 6 * unit, 9 * unit)
                    cubicTo(7 * unit, 2 * unit, 17 * unit, 2 * unit, 18 * unit, 9 * unit)
                    cubicTo(19 * unit, 12 * unit, 18 * unit, 15 * unit, 20 * unit, 17 * unit)
                    close()
                },
                color,
                style = stroke,
            )
            drawArc(color, 0f, 180f, false, point(9, 15), Size(6 * unit, 6 * unit), style = stroke)
        }
        HomeGlyph.Download -> {
            path(4 to 15, 4 to 20, 20 to 20, 20 to 15)
            path(8 to 11, 12 to 15, 16 to 11)
            line(12, 3, 12, 14)
        }
        HomeGlyph.Database -> {
            val oval = Size(14 * unit, 5 * unit)
            drawOval(color, point(5, 3), oval, style = stroke)
            line(5, 5.5, 5, 18)
            line(19, 5.5, 19, 18)
            drawArc(color, 0f, 180f, false, point(5, 9), oval, style = stroke)
            drawArc(color, 0f, 180f, false, point(5, 15.5), oval, style = stroke)
        }
        HomeGlyph.Lock -> {
            rect(4, 9, 20, 21, 2.5)
            drawArc(color, 180f, 180f, false, point(7, 3), Size(10 * unit, 12 * unit), style = stroke)
            drawCircle(color, 1.4f * unit, point(12, 14))
            line(12, 14, 12, 17)
        }
        HomeGlyph.Eye, HomeGlyph.EyeOff -> {
            drawPath(
                Path().apply {
                    moveTo(2 * unit, 12 * unit)
                    cubicTo(7 * unit, 4 * unit, 17 * unit, 4 * unit, 22 * unit, 12 * unit)
                    cubicTo(17 * unit, 20 * unit, 7 * unit, 20 * unit, 2 * unit, 12 * unit)
                    close()
                },
                color,
                style = stroke,
            )
            drawCircle(color, 3 * unit, point(12, 12), style = stroke)
            if (glyph == HomeGlyph.EyeOff) line(3, 3, 21, 21)
        }
        HomeGlyph.Help -> {
            drawCircle(color, 9 * unit, point(12, 12), style = stroke)
            drawArc(color, 188f, 245f, false, point(9.5, 6.5), Size(5 * unit, 5 * unit), style = stroke)
            path(13.1 to 11.2, 12 to 12.3, 12 to 13.3)
            drawCircle(color, unit, point(12, 16.5))
        }
        HomeGlyph.Shield -> {
            drawPath(
                Path().apply {
                    moveTo(12 * unit, 3 * unit)
                    lineTo(20 * unit, 6 * unit)
                    lineTo(20 * unit, 12 * unit)
                    quadraticTo(20 * unit, 18 * unit, 12 * unit, 21 * unit)
                    quadraticTo(4 * unit, 18 * unit, 4 * unit, 12 * unit)
                    lineTo(4 * unit, 6 * unit)
                    close()
                },
                color,
                style = stroke,
            )
            path(9 to 12, 11 to 14, 15 to 10)
        }
        HomeGlyph.Home -> {
            path(3 to 10, 12 to 3, 21 to 10, 20 to 10, 20 to 21, 4 to 21, 4 to 10)
            path(9 to 21, 9 to 15, 15 to 15, 15 to 21)
        }
        HomeGlyph.History -> {
            drawCircle(color, 8.5f * unit, point(12, 12), style = stroke)
            path(12 to 7, 12 to 12, 15.5 to 14)
        }
        HomeGlyph.Wallet -> {
            rect(3, 5, 21, 20, 2.5)
            path(20 to 10, 15 to 10, 15 to 15, 20 to 15)
            drawCircle(color, 0.85f * unit, point(17.5, 12.5))
        }
        HomeGlyph.Profile -> {
            drawCircle(color, 3.3f * unit, point(12, 8), style = stroke)
            drawArc(color, 195f, 150f, false, point(5, 14), Size(14 * unit, 10 * unit), style = stroke)
        }
        HomeGlyph.Add -> {
            line(12, 5, 12, 19)
            line(5, 12, 19, 12)
        }
        HomeGlyph.Income -> {
            path(17 to 7, 7 to 17)
            path(7 to 10, 7 to 17, 14 to 17)
        }
        HomeGlyph.Expense -> {
            path(7 to 17, 17 to 7)
            path(10 to 7, 17 to 7, 17 to 14)
        }
        HomeGlyph.Transfer -> {
            path(4 to 8, 20 to 8, 17 to 5)
            path(20 to 16, 4 to 16, 7 to 19)
        }
        HomeGlyph.Categories -> {
            rect(4, 4, 10, 10, 1.4)
            rect(14, 4, 20, 10, 1.4)
            rect(4, 14, 10, 20, 1.4)
            rect(14, 14, 20, 20, 1.4)
        }
        HomeGlyph.Analytics -> {
            path(4 to 4, 4 to 20, 21 to 20)
            line(8, 16, 8, 12)
            line(13, 16, 13, 8)
            line(18, 16, 18, 5)
        }
        HomeGlyph.LineChart -> {
            path(4 to 4, 4 to 20, 21 to 20)
            path(6.5 to 15, 11 to 10.5, 15 to 13, 20 to 6.5)
        }
        HomeGlyph.Budget -> {
            drawCircle(color, 8 * unit, point(12, 12), style = stroke)
            path(12 to 4, 12 to 12, 18.6 to 16.5)
            line(12, 12, 20, 12)
        }
        HomeGlyph.Subscriptions -> {
            drawArc(color, 205f, 155f, false, point(4.5, 4.5), Size(15 * unit, 15 * unit), style = stroke)
            drawArc(color, 25f, 155f, false, point(4.5, 4.5), Size(15 * unit, 15 * unit), style = stroke)
            path(16 to 8, 19.5 to 8, 19.5 to 4.5)
            path(8 to 16, 4.5 to 16, 4.5 to 19.5)
        }
        HomeGlyph.Bank -> {
            path(3 to 8, 12 to 3, 21 to 8, 3 to 8)
            line(6, 10, 6, 17)
            line(12, 10, 12, 17)
            line(18, 10, 18, 17)
            line(4, 20, 20, 20)
        }
        HomeGlyph.Card -> {
            rect(3, 5, 21, 19, 2.5)
            line(3, 10, 21, 10)
            line(6, 15, 10, 15)
        }
        HomeGlyph.Phone -> {
            rect(7, 3, 17, 21, 2.5)
            line(11, 17, 13, 17)
        }
        HomeGlyph.More -> {
            for (x in 6..18 step 6) drawCircle(color, 1.3f * unit, point(x, 12))
        }
        HomeGlyph.Edit -> {
            path(4 to 20, 4 to 16, 15.5 to 4.5, 19.5 to 8.5, 8 to 20, 4 to 20)
            line(13.5, 6.5, 17.5, 10.5)
        }
        HomeGlyph.Delete -> {
            line(4, 7, 20, 7)
            path(9 to 7, 9 to 4, 15 to 4, 15 to 7)
            path(6 to 7, 7 to 20, 17 to 20, 18 to 7)
            line(10, 11, 10, 16)
            line(14, 11, 14, 16)
        }
        HomeGlyph.Calendar -> {
            rect(4, 5.5, 20, 21, 2.5)
            line(4, 10, 20, 10)
            line(8, 3, 8, 7.5)
            line(16, 3, 16, 7.5)
            drawCircle(color, 1.15f * unit, point(12, 15.5))
        }
        HomeGlyph.Backspace -> {
            path(3 to 12, 8.5 to 6, 21 to 6, 21 to 18, 8.5 to 18, 3 to 12)
            line(12, 9, 18, 15)
            line(18, 9, 12, 15)
        }
        HomeGlyph.Utensils -> {
            path(4 to 4, 4 to 8, 5.5 to 10, 8.5 to 10, 10 to 8, 10 to 4)
            line(7, 4, 7, 21)
            path(18 to 21, 18 to 4, 15 to 7, 14 to 12, 18 to 12)
        }
        HomeGlyph.ShoppingBag -> {
            rect(4, 7, 20, 21, 2)
            drawArc(color, 180f, 180f, false, point(8.5, 3), Size(7 * unit, 8 * unit), style = stroke)
        }
        HomeGlyph.Car -> {
            path(5 to 10, 7 to 5, 17 to 5, 19 to 10)
            rect(3, 10, 21, 18, 2)
            line(6, 14, 8, 14)
            line(16, 14, 18, 14)
            line(5, 18, 5, 21)
            line(19, 18, 19, 21)
        }
        HomeGlyph.Receipt -> {
            path(6 to 21, 6 to 3, 18 to 3, 18 to 21, 15 to 19, 12 to 21, 9 to 19, 6 to 21)
            line(9, 8, 15, 8)
            line(9, 12, 15, 12)
        }
        HomeGlyph.Medical -> {
            rect(4, 4, 20, 20, 4)
            line(12, 8, 12, 16)
            line(8, 12, 16, 12)
        }
        HomeGlyph.Play -> {
            rect(3, 5, 21, 19, 3)
            path(10 to 9, 15 to 12, 10 to 15, 10 to 9)
        }
        HomeGlyph.Briefcase -> {
            rect(3, 7, 21, 20, 2)
            path(8 to 7, 8 to 4, 16 to 4, 16 to 7)
            line(3, 13, 21, 13)
            line(12, 12, 12, 15)
        }
        HomeGlyph.Gift -> {
            rect(3, 8, 21, 12, 1)
            path(5 to 12, 5 to 21, 19 to 21, 19 to 12)
            line(12, 8, 12, 21)
            path(12 to 8, 8 to 8, 6.5 to 6.5, 6.5 to 4.5, 8.5 to 3.5, 10 to 4.5, 12 to 8)
            path(12 to 8, 16 to 8, 17.5 to 6.5, 17.5 to 4.5, 15.5 to 3.5, 14 to 4.5, 12 to 8)
        }
        HomeGlyph.Chevron -> path(9 to 6, 15 to 12, 9 to 18)
        HomeGlyph.Back -> {
            path(13 to 6, 7 to 12, 13 to 18)
            line(8, 12, 20, 12)
        }
        HomeGlyph.Check -> path(5 to 12.5, 10 to 17.5, 19 to 7)
        HomeGlyph.Camera -> {
            path(3 to 8.5, 7.5 to 8.5, 9.5 to 5.5, 14.5 to 5.5, 16.5 to 8.5, 21 to 8.5, 21 to 19, 3 to 19, 3 to 8.5)
            drawCircle(color, 3.2f * unit, point(12, 13.5), style = stroke)
        }
        HomeGlyph.Filter -> {
            line(4, 7, 20, 7)
            line(7, 12, 17, 12)
            line(10, 17, 14, 17)
        }
        HomeGlyph.DragHandle -> {
            for (y in listOf(6.5f, 12f, 17.5f)) {
                drawCircle(color, 1.15f * unit, point(9, y))
                drawCircle(color, 1.15f * unit, point(15, y))
            }
        }
        HomeGlyph.Reorder -> {
            path(5 to 8, 8 to 5, 11 to 8)
            line(8, 5, 8, 19)
            path(13 to 16, 16 to 19, 19 to 16)
            line(16, 5, 16, 19)
        }
        HomeGlyph.Compass -> {
            drawCircle(color, 9f * unit, point(12, 12), style = stroke)
            path(9.5 to 9.5, 15.5 to 8.5, 14.5 to 14.5, 8.5 to 15.5, 9.5 to 9.5)
        }
        HomeGlyph.ChevronUp -> path(6 to 15, 12 to 9, 18 to 15)
        HomeGlyph.ChevronDown -> path(6 to 9, 12 to 15, 18 to 9)
        HomeGlyph.ChevronLeft -> path(15 to 6, 9 to 12, 15 to 18)
    }
}
