package com.kicklite.presentation.splash

import android.graphics.Bitmap
import android.graphics.Path

/**
 * Turns the raster Kick logo into a vector outline the particle engine can sample.
 * The bitmap is shrunk to a small alpha mask and the outer edge of each shape is traced.
 */
class LogoOutline(val path: Path, val maskW: Int, val maskH: Int) {
    companion object {
        private const val MASK = 128
        private val DX = intArrayOf(-1, -1, 0, 1, 1, 1, 0, -1)
        private val DY = intArrayOf(0, -1, -1, -1, 0, 1, 1, 1)

        fun from(src: Bitmap): LogoOutline? {
            return try {
                val scale = MASK.toFloat() / maxOf(src.width, src.height)
                val w = maxOf(1, (src.width * scale).toInt())
                val h = maxOf(1, (src.height * scale).toInt())
                val small = Bitmap.createScaledBitmap(src.copy(Bitmap.Config.ARGB_8888, false), w, h, true)
                val px = IntArray(w * h)
                small.getPixels(px, 0, w, 0, 0, w, h)
                val fg = BooleanArray(w * h) { (px[it] ushr 24) > 110 }
                val total = fg.count { it }
                if (total == 0) return null

                val label = IntArray(w * h)
                val comps = ArrayList<Pair<Int, Int>>() // start index (top-left most), area
                var next = 1
                val queue = IntArray(w * h)
                for (i in fg.indices) {
                    if (!fg[i] || label[i] != 0) continue
                    var head = 0; var tail = 0
                    queue[tail++] = i; label[i] = next
                    var area = 0
                    while (head < tail) {
                        val c = queue[head++]; area++
                        val cx = c % w; val cy = c / w
                        for (d in 0 until 8 step 2) {
                            val nx = cx + DX[d]; val ny = cy + DY[d]
                            if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue
                            val n = ny * w + nx
                            if (fg[n] && label[n] == 0) { label[n] = next; queue[tail++] = n }
                        }
                    }
                    comps.add(i to area)
                    next++
                }

                val path = Path()
                val big = comps.filter { it.second >= total * 0.015f }
                    .sortedByDescending { it.second }.take(3)
                for ((start, _) in big) {
                    val pts = trace(fg, w, h, start)
                    if (pts.size < 6) continue
                    val stride = maxOf(1, pts.size / 160)
                    var first = true
                    var k = 0
                    while (k < pts.size) {
                        val x = pts[k] % w + 0.5f
                        val y = pts[k] / w + 0.5f
                        if (first) { path.moveTo(x, y); first = false } else path.lineTo(x, y)
                        k += stride
                    }
                    path.close()
                }
                if (path.isEmpty) null else LogoOutline(path, w, h)
            } catch (_: Throwable) {
                null
            }
        }

        // Moore-neighbour outer boundary trace starting at the top-left-most pixel of a shape.
        private fun trace(fg: BooleanArray, w: Int, h: Int, start: Int): List<Int> {
            val out = ArrayList<Int>()
            val sx = start % w; val sy = start / w
            var cx = sx; var cy = sy
            var d = 0 // direction from current pixel towards the backtrack (west = background)
            var steps = 0
            do {
                out.add(cy * w + cx)
                var moved = false
                for (k in 1..8) {
                    val idx = (d + k) % 8
                    val nx = cx + DX[idx]; val ny = cy + DY[idx]
                    if (nx in 0 until w && ny in 0 until h && fg[ny * w + nx]) {
                        val prev = (idx + 7) % 8
                        val bx = cx + DX[prev]; val by = cy + DY[prev]
                        cx = nx; cy = ny
                        // direction from new current pixel towards the backtrack pixel
                        var nd = 0
                        for (q in 0 until 8) if (cx + DX[q] == bx && cy + DY[q] == by) { nd = q; break }
                        d = nd
                        moved = true
                        break
                    }
                }
                if (!moved) break
                steps++
            } while (!(cx == sx && cy == sy) && steps < 20000)
            return out
        }
    }
}
