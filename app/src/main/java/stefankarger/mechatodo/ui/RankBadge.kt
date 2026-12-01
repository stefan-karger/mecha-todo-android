package stefankarger.mechatodo.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import stefankarger.mechatodo.R
import stefankarger.mechatodo.domain.BaseRank
import stefankarger.mechatodo.domain.identityForLevel
import stefankarger.mechatodo.domain.pipsForLevel

/**
 * The approved rank badge for [level]: one of nine fixed 32-unit drawings, tinted with one color,
 * plus zero to four pips below base ranks. Every Marshal shares one badge; designations change
 * text only. The badge is decorative: the identity text next to it carries the meaning.
 */
@Composable
fun RankBadge(level: Long, size: Dp, modifier: Modifier = Modifier) {
    val rank = identityForLevel(level).rank
    val pips = pipsForLevel(level)
    val vector = remember(rank, pips) { badgeVector(rank, pips) }
    Icon(vector, contentDescription = null, modifier = modifier.size(size), tint = MaterialTheme.colorScheme.primary)
}

@StringRes
fun rankName(rank: BaseRank): Int = when (rank) {
    BaseRank.Cadet -> R.string.rank_cadet
    BaseRank.Specialist -> R.string.rank_specialist
    BaseRank.Sergeant -> R.string.rank_sergeant
    BaseRank.Lieutenant -> R.string.rank_lieutenant
    BaseRank.Captain -> R.string.rank_captain
    BaseRank.Major -> R.string.rank_major
    BaseRank.Colonel -> R.string.rank_colonel
    BaseRank.General -> R.string.rank_general
    BaseRank.Marshal -> R.string.rank_marshal
}

/** One filled shape: one or more closed polygons, with even-odd fill when it has a hole. */
private class BadgeShape(val evenOdd: Boolean, val polygons: List<FloatArray>)

private fun polygon(vararg points: Float) = BadgeShape(false, listOf(points))

/** Approved geometry, copied point for point from Web V1 src/app/badge-geometry.ts. */
private val GEOMETRY: Map<BaseRank, List<BadgeShape>> = mapOf(
    BaseRank.Cadet to listOf(
        polygon(3f, 9.4f, 16f, 17.4f, 29f, 9.4f, 29f, 14.4f, 16f, 22.4f, 3f, 14.4f),
    ),
    BaseRank.Specialist to listOf(
        polygon(3.5f, 5.8f, 16f, 13.3f, 28.5f, 5.8f, 28.5f, 11f, 16f, 18.5f, 3.5f, 11f),
        polygon(3.5f, 12.6f, 16f, 20.1f, 28.5f, 12.6f, 28.5f, 17.8f, 16f, 25.3f, 3.5f, 17.8f),
    ),
    BaseRank.Sergeant to listOf(
        polygon(4f, 2.6f, 16f, 9.8f, 28f, 2.6f, 28f, 7.4f, 16f, 14.6f, 4f, 7.4f),
        polygon(4f, 9f, 16f, 16.2f, 28f, 9f, 28f, 13.8f, 16f, 21f, 4f, 13.8f),
        polygon(4f, 15.4f, 16f, 22.6f, 28f, 15.4f, 28f, 20.2f, 16f, 27.4f, 4f, 20.2f),
    ),
    BaseRank.Lieutenant to listOf(
        polygon(16f, 3.2f, 23.2f, 14.6f, 16f, 26f, 8.8f, 14.6f),
    ),
    BaseRank.Captain to listOf(
        polygon(16f, 2.5f, 20f, 8.4f, 16f, 14.3f, 12f, 8.4f),
        polygon(16f, 15.7f, 20f, 21.6f, 16f, 27.5f, 12f, 21.6f),
    ),
    BaseRank.Major to listOf(
        polygon(16f, 7.8f, 20.7f, 15.6f, 16f, 23.4f, 11.3f, 15.6f),
        polygon(2f, 10.6f, 12.6f, 10.6f, 11.1f, 13.2f, 3.6f, 13.2f),
        polygon(30f, 10.6f, 19.4f, 10.6f, 20.9f, 13.2f, 28.4f, 13.2f),
        polygon(4.3f, 14.4f, 10.4f, 14.4f, 9.8f, 15.6f, 10.6f, 17f, 5.9f, 17f),
        polygon(27.7f, 14.4f, 21.6f, 14.4f, 22.2f, 15.6f, 21.4f, 17f, 26.1f, 17f),
        polygon(6.6f, 18.2f, 11.3f, 18.2f, 12.8f, 20.8f, 8.2f, 20.8f),
        polygon(25.4f, 18.2f, 20.7f, 18.2f, 19.2f, 20.8f, 23.8f, 20.8f),
    ),
    BaseRank.Colonel to listOf(
        BadgeShape(
            evenOdd = true,
            polygons = listOf(
                floatArrayOf(16f, 2f, 25.9f, 7.95f, 25.9f, 21.55f, 16f, 27.5f, 6.1f, 21.55f, 6.1f, 7.95f),
                floatArrayOf(16f, 3.65f, 7.5f, 8.8f, 7.5f, 20.7f, 16f, 25.85f, 24.5f, 20.7f, 24.5f, 8.8f),
            ),
        ),
        polygon(16f, 4.95f, 17.95f, 6.1f, 17.95f, 23.4f, 16f, 24.55f, 14.05f, 23.4f, 14.05f, 6.1f),
        polygon(8.9f, 9.6f, 12f, 7.8f, 12f, 21.7f, 8.9f, 19.8f),
        polygon(23.1f, 9.6f, 20f, 7.8f, 20f, 21.7f, 23.1f, 19.8f),
    ),
    BaseRank.General to listOf(
        polygon(16f, 6.5f, 18.1f, 12.5f, 23f, 12.5f, 18.9f, 16.2f, 21f, 23f, 16f, 19.4f, 11f, 23f, 13.1f, 16.2f, 9f, 12.5f, 13.9f, 12.5f),
        polygon(2f, 10f, 13.3f, 10f, 12.8f, 11.4f, 6.4f, 11.4f, 8f, 12.8f, 3.6f, 12.8f),
        polygon(30f, 10f, 18.7f, 10f, 19.2f, 11.4f, 25.6f, 11.4f, 24f, 12.8f, 28.4f, 12.8f),
        polygon(4.3f, 14f, 9.4f, 14f, 11.8f, 16.1f, 11.6f, 16.6f, 5.9f, 16.6f),
        polygon(27.7f, 14f, 22.6f, 14f, 20.2f, 16.1f, 20.4f, 16.6f, 26.1f, 16.6f),
        polygon(6.6f, 17.8f, 11.2f, 17.8f, 10.4f, 20.4f, 8.2f, 20.4f),
        polygon(25.4f, 17.8f, 20.8f, 17.8f, 21.6f, 20.4f, 23.8f, 20.4f),
    ),
    BaseRank.Marshal to listOf(
        polygon(16f, 2f, 19.3f, 11.8f, 16f, 21.6f, 12.7f, 11.8f),
        polygon(13.2f, 7.65f, 11.25f, 12.4f, 8.9f, 11.1f),
        polygon(18.8f, 7.65f, 20.75f, 12.4f, 23.1f, 11.1f),
        polygon(2f, 8.2f, 11f, 13.1f, 16f, 25.9f, 21f, 13.1f, 30f, 8.2f, 28.2f, 12.7f, 21.8f, 16.9f, 16f, 28f, 10.2f, 16.9f, 3.8f, 12.7f),
        polygon(4.3f, 14f, 9.8f, 17.4f, 12.9f, 24f, 6.2f, 18.7f),
        polygon(27.7f, 14f, 22.2f, 17.4f, 19.1f, 24f, 25.8f, 18.7f),
    ),
)

/** Pip squares at x = 10, 14, 18, 22 and y = 29, two units wide (Web V1 RankBadge.tsx). */
private val PIP_X = floatArrayOf(10f, 14f, 18f, 22f)

private fun badgeVector(rank: BaseRank, pips: Int): ImageVector =
    ImageVector.Builder(
        name = "badge-${rank.name}-$pips",
        defaultWidth = 32.dp,
        defaultHeight = 32.dp,
        viewportWidth = 32f,
        viewportHeight = 32f,
    ).apply {
        for (shape in GEOMETRY.getValue(rank)) {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = if (shape.evenOdd) PathFillType.EvenOdd else PathFillType.NonZero,
            ) { shape.polygons.forEach { closedPolygon(it) } }
        }
        for (index in 0 until pips) {
            path(fill = SolidColor(Color.Black)) {
                val x = PIP_X[index]
                moveTo(x, 29f)
                lineTo(x + 2f, 29f)
                lineTo(x + 2f, 31f)
                lineTo(x, 31f)
                close()
            }
        }
    }.build()

private fun PathBuilder.closedPolygon(points: FloatArray) {
    moveTo(points[0], points[1])
    for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
    close()
}
