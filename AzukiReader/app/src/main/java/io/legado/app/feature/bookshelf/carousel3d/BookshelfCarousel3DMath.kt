package io.legado.app.feature.bookshelf.carousel3d

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

/**
 * 书架顶部三大真实 3D 轮播模式。
 */
enum class CarouselMode {
    /** 模式 A：3D 倾斜轨道环形轮播（仿 OPEN FOLIO：往左上倾的 3D 环 + 8 张贴环照片） */
    ORBIT_RING,

    /** 模式 B：3D 唱片书墙（微微往下冒的圆弧 + 5 张可见、两边半露拉伸 + 点击 180° 翻转） */
    COVER_FLOW_FLIP,

    /** 模式 C：3D 书架轮盘（严格按图 3《深空夜航》排版 + 书架主题配色 + 底部旋转角度环） */
    CYLINDER_GALLERY,
}

/**
 * 三维空间点（右手屏幕坐标系：+X 向右，+Y 向下，+Z 朝向观察者/前景，-Z 远离观察者/后景）。
 */
data class Vec3(
    val x: Float,
    val y: Float,
    val z: Float,
)

/**
 * 轨道线 3D 投影采样点（与卡片共享同一套 3D 倾斜与透视方程，绝非 2D 扁椭圆）。
 */
data class OrbitSamplePoint(
    val screenX: Float,
    val screenY: Float,
    val zPx: Float,
    val depth01: Float,
)

/**
 * 单张书籍卡片经过 3D 空间坐标、欧拉角与透视投影计算后的完整渲染状态。
 *
 * 所有绘制参数都由此结构确定，每帧严格按 [zPx] 从小到大（由远及近）排序执行 Painter's Algorithm。
 */
data class CardTransform3D(
    val slot: Int,
    val bookIndex: Int,
    val relOffset: Float,
    val xPx: Float,
    val yPx: Float,
    val zPx: Float,
    val rotationXDeg: Float,
    val rotationYDeg: Float,
    val rotationZDeg: Float,
    val scale: Float,
    /** 额外水平拉扯倍率（用于模式 B 两侧半露边缘卡片的镜头拉伸张力，其余模式为 1f）。 */
    val stretchX: Float = 1f,
    val alpha: Float,
    val dimOverlayAlpha: Float,
    val shadowElevationDp: Float,
    val isForeground: Boolean,
    val isCenterFocus: Boolean,
    val zOrder: Float,
    /** 模式 C 书架轮盘内侧纸页厚度显露系数 [0..1]（C 位正中为 0，左右翼平滑显露书页厚边）。 */
    val sideThicknessFraction: Float = 0f,
)

/**
 * 法阵咒语环上的单个字符/星符槽位（按 360° 均匀分布，短书名自动重复且保留清晰间距不连字）。
 */
data class SpellGlyphSpec(
    val text: String,
    val baseAngleRad: Float,
    val isSeparator: Boolean,
)

/**
 * 书架 3D 轮播纯数学核心引擎（无 Android/Compose 运行期依赖，支持 JVM 单元测试校验）。
 */
object BookshelfCarousel3DMath {

    /** 模式 A 倾斜轨道参数：8 张均匀贴在往左上倾斜的 3D 复合环上（tiltX = 18°, tiltZ = -14°）。 */
    const val ORBIT_TILT_X_DEG: Float = 18f
    const val ORBIT_TILT_Z_DEG: Float = -14f
    const val ORBIT_VISIBLE_SLOTS: Int = 8
    const val ORBIT_MIN_SCALE: Float = 0.56f
    const val ORBIT_MAX_SCALE: Float = 1.00f
    const val ORBIT_MIN_ALPHA: Float = 0.45f
    const val ORBIT_MAX_ALPHA: Float = 1.00f
    /** 宽幅行星+天使+水流复合环的内外半径比例与内圈咒语环半径比例。 */
    const val ORBIT_HALO_INNER_RATIO: Float = 0.78f
    const val ORBIT_HALO_OUTER_RATIO: Float = 1.19f
    const val ORBIT_SPELL_RADIUS_RATIO: Float = 0.68f

    /** 模式 B 唱片书墙参数：同屏 5 张（中 3 整张 + 两边半露拉伸）+ 圆弧微微往下冒。 */
    const val COVERFLOW_CENTER_DEADZONE: Float = 0.08f
    const val COVERFLOW_HALF_WINDOW: Int = 3
    const val COVERFLOW_MAX_YAW_DEG: Float = 36f
    const val COVERFLOW_EDGE_STRETCH_X: Float = 0.24f

    /** 模式 C 书架轮盘参数（对齐图 7 清爽直立 3:4 精装书马蹄形轮盘）。 */
    const val WHEEL_VISIBLE_SLOTS: Int = 18
    const val WHEEL_TILT_X_DEG: Float = 14f
    const val WHEEL_BOOK_PITCH_X_DEG: Float = 0f

    /** 真实 3D 透视相机焦距系数（与 Compose graphicsLayer.cameraDistance 对应）。 */
    const val CAMERA_DISTANCE_FACTOR: Float = 18f

    /**
     * 将三维点绕 X 轴旋转 [tiltXDeg]（俯视倾角），再绕 Z 轴旋转 [tiltZDeg]（斜切角）。
     *
     * - 原始水平圆环处于 XZ 平面（y = 0，z = +R 为前景，z = -R 为后景）；
     * - 正俯仰 tiltX 使前景向屏幕下方 (+y) 展开、后景向屏幕上方 (-y) 抬升；
     * - 负斜切 tiltZ（-14°）使整环轴线朝**左上方**倾斜（左低右高，照片顶缘统一朝左上斜贴圆环）。
     */
    fun rotateOrbitPoint3D(
        point: Vec3,
        tiltXDeg: Float = ORBIT_TILT_X_DEG,
        tiltZDeg: Float = ORBIT_TILT_Z_DEG,
    ): Vec3 {
        val rx = tiltXDeg * (PI.toFloat() / 180f)
        val rz = tiltZDeg * (PI.toFloat() / 180f)
        val cosX = cos(rx)
        val sinX = sin(rx)
        val cosZ = cos(rz)
        val sinZ = sin(rz)

        val y1 = point.y * cosX + point.z * sinX
        val z1 = point.z * cosX - point.y * sinX

        val x2 = point.x * cosZ - y1 * sinZ
        val y2 = point.x * sinZ + y1 * cosZ
        return Vec3(x = x2, y = y2, z = z1)
    }

    /** 针孔透视投影系数：`focalLength / (focalLength - z)`。 */
    fun perspectiveFactor(zPx: Float, focalLengthPx: Float): Float {
        val safeFocal = focalLengthPx.coerceAtLeast(1f)
        val denom = (safeFocal - zPx).coerceAtLeast(safeFocal * 0.35f)
        return safeFocal / denom
    }

    /** 连续槽位下标映射到真实书目索引 [0, bookCount)。 */
    fun resolveBookIndex(slot: Int, bookCount: Int, infiniteLoop: Boolean): Int {
        if (bookCount <= 0) return 0
        return if (infiniteLoop) {
            ((slot % bookCount) + bookCount) % bookCount
        } else {
            slot.coerceIn(0, bookCount - 1)
        }
    }

    /**
     * 模式 A（ORBIT_RING — 仿 OPEN FOLIO）：
     * - 整环 8 张（每张间隔 45°），刚体贴附在往左上倾斜（tiltX=18°, tiltZ=-14°）的 3D 轨道周围；
     * - 全部 8 张卡片保持与圆柱轴一致的左上倾角 `rotationZ = -14°` 并沿切线 `rotationY = -θ` 透视旋转，
     *   彻底还原参考视频中「整体往左上的环周围贴着 8 张照片」的刚体 3D 环绕质感。
     */
    fun computeOrbitCard(
        slot: Int,
        bookCount: Int,
        scrollProgress: Float,
        infiniteLoop: Boolean,
        radiusPx: Float,
        focalLengthPx: Float,
        ringSlots: Int = ORBIT_VISIBLE_SLOTS,
    ): CardTransform3D {
        val safeSlots = ringSlots.coerceAtLeast(4)
        val relOffset = slot - scrollProgress
        val thetaRad = relOffset * (2f * PI.toFloat() / safeSlots)
        val sinT = sin(thetaRad)
        val cosT = cos(thetaRad)

        val rawPoint = Vec3(
            x = radiusPx * sinT,
            y = 0f,
            z = radiusPx * cosT,
        )
        val rotated = rotateOrbitPoint3D(rawPoint, ORBIT_TILT_X_DEG, ORBIT_TILT_Z_DEG)
        val persp = perspectiveFactor(rotated.z, focalLengthPx)
        val screenX = rotated.x * persp
        val screenY = rotated.y * persp

        val depth01 = ((cosT + 1f) * 0.5f).coerceIn(0f, 1f)
        val isForeground = rotated.z >= 0f

        val scale = lerp(ORBIT_MIN_SCALE, ORBIT_MAX_SCALE, depth01)
        val alpha = lerp(ORBIT_MIN_ALPHA, ORBIT_MAX_ALPHA, depth01)

        // 卡片作为刚体贴在斜向圆柱外壁：
        // - Compose graphicsLayer 中正 rotationY 使左侧更近、右侧退远（封面朝右前），负 rotationY 朝左前；
        //   故前景半圈用 +theta 使卡片沿圆柱外切面自然向左右包绕（与 OPEN FOLIO 视频完全一致）；
        // - rotationZ 保持与斜向圆柱轴一致（-14° 朝左上倾），确保前后左右 8 张卡片统一贴环不散架。
        val thetaDegWrapped = wrapAngleDeg(thetaRad * (180f / PI.toFloat()))
        val rotationYDeg = if (abs(thetaDegWrapped) <= 90f) {
            (thetaDegWrapped * 0.91f).coerceIn(-82f, 82f)
        } else {
            val mirrored = (180f - abs(thetaDegWrapped)) * sign(thetaDegWrapped)
            (-mirrored * 0.78f).coerceIn(-74f, 74f)
        }
        val rotationXDeg = ORBIT_TILT_X_DEG * 0.42f * cosT
        val rotationZDeg = ORBIT_TILT_Z_DEG

        // 严格五层 Z 轴穿插：后景卡 [0..40] < 后轨 [45] < 居中大字 [50] < 前轨 [55] < 前景卡 [60..100]
        val zNorm = ((rotated.z / radiusPx.coerceAtLeast(1f)) + 1f) * 0.5f
        val zOrder = if (isForeground) {
            60f + zNorm.coerceIn(0f, 1f) * 40f
        } else {
            zNorm.coerceIn(0f, 1f) * 40f
        }

        return CardTransform3D(
            slot = slot,
            bookIndex = resolveBookIndex(slot, bookCount, infiniteLoop),
            relOffset = relOffset,
            xPx = screenX,
            yPx = screenY,
            zPx = rotated.z,
            rotationXDeg = rotationXDeg,
            rotationYDeg = rotationYDeg,
            rotationZDeg = rotationZDeg,
            scale = scale,
            stretchX = 1f,
            alpha = alpha,
            dimOverlayAlpha = ((1f - depth01) * 0.14f).coerceIn(0f, 0.14f),
            shadowElevationDp = lerp(3f, 16f, depth01),
            isForeground = isForeground,
            isCenterFocus = isForeground && abs(sinT) < 0.42f && abs(relOffset) < 0.48f,
            zOrder = zOrder,
        )
    }

    /**
     * 使用与卡片完全一致的 3D 轨道方程 + 空间倾角 + 透视投影采样轨道环（支持行星宽环/交织天使环自定义倾角）。
     */
    fun sampleOrbitRing3D(
        radiusPx: Float,
        focalLengthPx: Float,
        segments: Int = 96,
        tiltXDeg: Float = ORBIT_TILT_X_DEG,
        tiltZDeg: Float = ORBIT_TILT_Z_DEG,
    ): List<OrbitSamplePoint> {
        val count = segments.coerceAtLeast(24)
        val safeRadius = radiusPx.coerceAtLeast(1f)
        return List(count + 1) { idx ->
            val theta = (idx.toFloat() / count) * (2f * PI.toFloat())
            val raw = Vec3(
                x = safeRadius * sin(theta),
                y = 0f,
                z = safeRadius * cos(theta),
            )
            val rotated = rotateOrbitPoint3D(raw, tiltXDeg, tiltZDeg)
            val persp = perspectiveFactor(rotated.z, focalLengthPx)
            val depth01 = ((rotated.z / safeRadius) + 1f).coerceIn(0f, 2f) * 0.5f
            OrbitSamplePoint(
                screenX = rotated.x * persp,
                screenY = rotated.y * persp,
                zPx = rotated.z,
                depth01 = depth01.coerceIn(0f, 1f),
            )
        }
    }

    /**
     * 将书名排布为 360° 法阵咒语环字符表：
     * - 字号精巧不喧宾夺主；
     * - 书名较短时按 360° 自动重复多组，每组之间强制保留宽敞留白与「✦」法阵星符分隔，绝不首尾粘连；
     * - 书名较长时洁净截断为精炼咒文段并重复 2 组，保证整圈法阵视觉均衡。
     */
    fun buildOrbitSpellRingGlyphs(title: String): List<SpellGlyphSpec> {
        val cleaned = title
            .replace(Regex("[\\r\\n\\t]+"), " ")
            .trim()
            .take(10)
            .trim()
        if (cleaned.isEmpty()) return emptyList()

        val chars = cleaned.map { it.toString() }
        val charCount = chars.size
        val repeatCount = when {
            charCount <= 3 -> 5
            charCount <= 5 -> 4
            charCount <= 7 -> 3
            else -> 2
        }

        val twoPi = 2f * PI.toFloat()
        val sectorRad = twoPi / repeatCount.toFloat()
        // 每段中文字占据不超过 52% 扇区弧度，确保每组词之间有清晰开阔的法阵空白间隔（绝不连成一坨）
        val maxTextArc = sectorRad * 0.50f
        val idealStep = (twoPi / 44f)
        val charStep = if (charCount <= 1) 0f else minOf(idealStep, maxTextArc / (charCount - 1).toFloat())
        val textSpan = charStep * (charCount - 1).coerceAtLeast(0)

        val result = ArrayList<SpellGlyphSpec>(repeatCount * (charCount + 1))
        for (rep in 0 until repeatCount) {
            val sectorCenter = rep * sectorRad
            val startAngle = sectorCenter - textSpan * 0.5f
            for (i in 0 until charCount) {
                if (chars[i].isBlank()) continue
                result.add(
                    SpellGlyphSpec(
                        text = chars[i],
                        baseAngleRad = startAngle + i * charStep,
                        isSeparator = false,
                    )
                )
            }
            // 在相邻两组词的空白正中央放置一颗极简法阵星符「✦」
            result.add(
                SpellGlyphSpec(
                    text = "✦",
                    baseAngleRad = sectorCenter + sectorRad * 0.5f,
                    isSeparator = true,
                )
            )
        }
        return result
    }

    /**
     * 模式 B（COVER_FLOW_FLIP — 唱片书墙）：
     * - **同屏显示 5 张**：正中 C 位主推书挺拔突出，±1 顺着后方巨幅黑胶唱片沟槽弧线自然倾角排布，±2 半露边缘带广角拉伸张力；
     * - **与巨幅唱片同心圆弧贴合**：依据与唱片一致的大半径同心圆方程计算纵向落差与切线倾角 `rotationZ`，彻底消除“横排贴纸感”；
     * - **点击居中卡触发 180° 3D 翻转**查看章节进度，滑动时叠加动态速度倾斜与拉伸。
     */
    fun computeCoverFlowCard(
        slot: Int,
        bookCount: Int,
        scrollProgress: Float,
        infiniteLoop: Boolean,
        viewportWidthPx: Float,
        cardWidthPx: Float,
        velocityLeanDeg: Float,
        focalLengthPx: Float,
    ): CardTransform3D {
        val d = slot - scrollProgress
        val absD = abs(d)
        val isDeadCenter = absD < COVERFLOW_CENTER_DEADZONE

        // 两边半露卡片施加精致的广角水平拉扯（stretchX > 1f），滑动时叠加柔和惯性张力
        val edgePullT = ((absD - 0.85f) / 1.15f).coerceIn(0f, 1f)
        val velocityStretch = (abs(velocityLeanDeg) / 14f).coerceIn(0f, 1f) * 0.09f * (0.35f + 0.65f * edgePullT)
        val stretchX = 1f + edgePullT * edgePullT * 0.24f + velocityStretch

        // 步距在保持同屏 5 张（中 3 完整 + 两边各半露）的前提下，为突出放大的 C 位主角与 ±1 留出优雅展陈呼吸空隙
        val pitchPx = (viewportWidthPx * 0.258f).coerceAtLeast(cardWidthPx * 1.12f)
        val stretchShiftPx = if (absD > 0.001f) {
            sign(d) * edgePullT * edgePullT * cardWidthPx * 0.14f
        } else 0f
        val x3d = d * pitchPx + stretchShiftPx

        // 与后方巨幅唱片同心的大半径 ∪ 形圆弧方程：
        // 中心（d = 0）落在唱片底弧正中略微下沉突出，±1 与 ±2 严格沿同一圆弧平滑上扬，呈现浑然一体的黑胶陈列感
        val concentricArcR = (viewportWidthPx * 1.32f).coerceAtLeast(cardWidthPx * 4.5f)
        val clampedX = x3d.coerceIn(-concentricArcR * 0.88f, concentricArcR * 0.88f)
        val arcRisePx = concentricArcR - kotlin.math.sqrt(
            (concentricArcR * concentricArcR - clampedX * clampedX).coerceAtLeast(1f)
        )
        val yArcPx = cardWidthPx * 0.15f - arcRisePx * 0.78f

        // 阶梯景深：主角书略微前探突出，±1 与 ±2 沿唱片曲面自然退入景深
        val zPx = -(absD * absD * cardWidthPx * 0.22f)
        val persp = perspectiveFactor(zPx, focalLengthPx)
        val screenX = x3d * persp
        val screenY = yArcPx * persp

        // 3D 曲面内收偏航角 + 沿唱片沟槽同心切线的自然倾角 rotationZ
        val baseYaw = if (isDeadCenter) {
            0f
        } else {
            val ramp = ((absD - COVERFLOW_CENTER_DEADZONE) / 0.22f).coerceIn(0f, 1f)
            (-d * 19f).coerceIn(-COVERFLOW_MAX_YAW_DEG, COVERFLOW_MAX_YAW_DEG) * ramp
        }
        val rotationYDeg = (baseYaw + velocityLeanDeg * 0.85f).coerceIn(-48f, 48f)

        // 沿唱片弧线切线自然摆角：d = 0 严格端正 0°，±1 约 ∓6°，±2 约 ∓12.5°
        val tangentRad = kotlin.math.asin((clampedX / concentricArcR).coerceIn(-0.85f, 0.85f))
        val rotationZDeg = (-tangentRad * (180f / PI.toFloat()) * 0.54f).coerceIn(-15f, 15f)

        // 强主次展陈比例：C 位主推 1.09x 挺拔聚焦，±1 收敛至 ~0.89x，±2 收敛至 ~0.79x，高级画册陈列层次立现
        val smoothCenterT = (absD / 1.0f).coerceIn(0f, 1f)
        val easeOutCenter = 1f - (1f - smoothCenterT) * (1f - smoothCenterT)
        val scale = if (isDeadCenter) {
            1.09f
        } else if (absD <= 1f) {
            lerp(1.09f, 0.89f, easeOutCenter)
        } else {
            (0.89f - 0.10f * (absD - 1f).coerceAtMost(1.5f)).coerceIn(0.75f, 0.89f)
        }
        val alpha = (1.0f - 0.14f * (absD - 1.05f).coerceAtLeast(0f).let { it * it }).coerceIn(0.38f, 1.0f)
        val dimOverlayAlpha = ((absD - 0.45f).coerceAtLeast(0f) * 0.09f).coerceIn(0f, 0.22f)
        val shadowElevation = if (isDeadCenter) 20f else (13f - absD * 3.2f).coerceIn(4f, 13f)

        return CardTransform3D(
            slot = slot,
            bookIndex = resolveBookIndex(slot, bookCount, infiniteLoop),
            relOffset = d,
            xPx = screenX,
            yPx = screenY,
            zPx = zPx,
            rotationXDeg = if (isDeadCenter) 0f else (absD * 2.4f).coerceAtMost(6f),
            rotationYDeg = rotationYDeg,
            rotationZDeg = rotationZDeg,
            scale = scale,
            stretchX = stretchX,
            alpha = alpha,
            dimOverlayAlpha = dimOverlayAlpha,
            shadowElevationDp = shadowElevation,
            isForeground = true,
            isCenterFocus = absD < 0.34f,
            zOrder = 100f + zPx * 0.08f - absD * 5f,
        )
    }

    /**
     * 模式 C（CYLINDER_GALLERY — 严格对齐图 3《深空夜航》宽敞马蹄形 3D 精装书轮盘）：
     * - 18 本标准 3:4 精装硬壳书沿宽敞椭圆环展开；
     * - 正中 C 位书完全正面旋正（`rotationY = 0°`）且左右留出清晰呼吸空隙；
     * - 左右翼书籍向中心内倾并展露厚实纸页侧边，后弧自然抬升退远淡化形成完整马蹄形环，严格按 zPx 画家排序。
     */
    fun computeBookWheelCard(
        slot: Int,
        bookCount: Int,
        scrollProgress: Float,
        infiniteLoop: Boolean,
        radiusXPx: Float,
        radiusYPx: Float,
        focalLengthPx: Float,
        ringSlots: Int = WHEEL_VISIBLE_SLOTS,
    ): CardTransform3D {
        val effectiveRing = ringSlots.coerceAtLeast(16)
        val delta = slot - scrollProgress
        val absDelta = abs(delta)
        val thetaRad = delta * (2f * PI.toFloat() / effectiveRing)
        val sinT = sin(thetaRad)
        val cosT = cos(thetaRad) // +1 正前 C 位，-1 正后弧
        val depth01 = ((cosT + 1f) * 0.5f).coerceIn(0f, 1f)

        // C 位焦点平滑包络（delta=0 为 1，离开 1 格归 0）
        val focusProximity = (1f - absDelta.coerceIn(0f, 1f)).let { t -> t * t * (3f - 2f * t) }

        // 为正中 C 位书左右留出图 3 同款清晰呼吸空隙
        val gapEnvelope = exp(-((absDelta - 1.15f) * (absDelta - 1.15f)) / 1.9f)
        val centerGapPushPx = if (absDelta > 0.001f && cosT > -0.15f) {
            val signD = if (delta > 0f) 1f else -1f
            signD * gapEnvelope * (1f - focusProximity) * (radiusXPx * 0.145f)
        } else 0f

        val x3d = radiusXPx * sinT + centerGapPushPx
        // 前排略沉、后弧抬升，并整体微微上提居中落在舞台安全框内，绝不越界遮挡下方文字或刻度环
        val y3d = radiusYPx * cosT - radiusYPx * 0.30f
        val z3d = radiusXPx * cosT
        val persp = perspectiveFactor(z3d, focalLengthPx)
        val screenX = x3d * persp
        val screenY = y3d * persp

        // C 位严格 0° 正面旋正；左右翼沿轮盘外切面优雅展开（右翼左缘更近封面朝右前 +yaw，左翼右缘更近封面朝左前 -yaw）
        val yawFront = sinT * 62f
        val yawBack = -sinT * 46f
        val blendedYaw = if (cosT >= 0f) {
            yawFront * (1f - focusProximity * 0.94f)
        } else {
            val backT = (-cosT).coerceIn(0f, 1f)
            yawFront * (1f - backT) + yawBack * backT
        }
        val finalRotationY = if (absDelta < 0.005f) 0f else blendedYaw
        val bookPitchX = WHEEL_BOOK_PITCH_X_DEG * (0.36f + 0.64f * cosT.coerceAtLeast(0f))

        val bookScale = (0.64f + 0.34f * depth01) + 0.08f * focusProximity
        // 马蹄形后正中留白：靠近正后方（cosT < -0.68）平滑淡出，还原图 3 后方清透留白
        val backCenterOpenFade = if (cosT < -0.62f) {
            ((cosT + 0.92f) / 0.30f).coerceIn(0f, 1f)
        } else 1f
        val rawAlpha = if (cosT >= 0f) {
            (0.80f + 0.20f * depth01).coerceIn(0.80f, 1f)
        } else {
            (0.24f + 0.56f * depth01).coerceIn(0.24f, 0.80f)
        }
        val bookAlpha = rawAlpha * backCenterOpenFade
        val sideThickness = ((absDelta - 0.12f) / 0.52f).coerceIn(0f, 1f)

        return CardTransform3D(
            slot = slot,
            bookIndex = resolveBookIndex(slot, bookCount, infiniteLoop),
            relOffset = delta,
            xPx = screenX,
            yPx = screenY,
            zPx = z3d,
            rotationXDeg = bookPitchX,
            rotationYDeg = finalRotationY,
            rotationZDeg = 0f,
            scale = bookScale,
            stretchX = 1f,
            alpha = bookAlpha,
            dimOverlayAlpha = ((1f - depth01) * 0.14f).coerceIn(0f, 0.14f),
            shadowElevationDp = if (focusProximity > 0.7f) 14f else (4f + 6f * depth01),
            isForeground = cosT >= 0f,
            isCenterFocus = absDelta < 0.38f,
            zOrder = depth01 * 100f + focusProximity * 35f,
            sideThicknessFraction = sideThickness,
        )
    }

    /**
     * 画家算法（Painter's Algorithm）动态 Z-Sorting：
     * 每一帧根据实时 `zPx` 严格从远到近（ascending）排序。
     */
    fun computeSortedFrame(
        mode: CarouselMode,
        bookCount: Int,
        scrollProgress: Float,
        infiniteLoop: Boolean,
        viewportWidthPx: Float,
        cardWidthPx: Float,
        cardSpacingPx: Float,
        focalLengthPx: Float,
        velocityLeanDeg: Float = 0f,
    ): List<CardTransform3D> {
        if (bookCount <= 0) return emptyList()
        val centerSlot = scrollProgress.roundToInt()

        val rawSlots: List<Int> = when (mode) {
            CarouselMode.ORBIT_RING -> {
                if (bookCount == 1) listOf(0)
                else {
                    // 严格 8 张贴环照片（-4..+3 共 8 个槽位，每 45° 一张）
                    val slots = (-4..3).map { centerSlot + it }
                    if (infiniteLoop) slots else slots.filter { it in 0 until bookCount }
                }
            }

            CarouselMode.COVER_FLOW_FLIP -> {
                if (bookCount == 1) listOf(0)
                else {
                    // 可视 5 张（-2..+2）+ 左右过渡槽位（±3）平滑滑入滑出
                    val slots = (-COVERFLOW_HALF_WINDOW..COVERFLOW_HALF_WINDOW).map { centerSlot + it }
                    if (infiniteLoop) slots else slots.filter { it in 0 until bookCount }
                }
            }

            CarouselMode.CYLINDER_GALLERY -> {
                if (bookCount == 1) listOf(0)
                else {
                    val slotCount = if (infiniteLoop) {
                        WHEEL_VISIBLE_SLOTS
                    } else {
                        bookCount.coerceIn(1, WHEEL_VISIBLE_SLOTS)
                    }
                    val half = slotCount / 2
                    val start = centerSlot - half
                    val slots = (start until start + slotCount).toList()
                    if (infiniteLoop) slots else slots.filter { it in 0 until bookCount }
                }
            }
        }

        val orbitRadiusPx = (viewportWidthPx * 0.42f).coerceAtLeast(cardWidthPx * 1.22f)
        val wheelRadiusXPx = (viewportWidthPx * 0.43f).coerceAtLeast(cardWidthPx * 1.45f)
        val wheelRadiusYPx = (wheelRadiusXPx * sin(WHEEL_TILT_X_DEG * (PI.toFloat() / 180f)))
            .coerceAtMost(cardWidthPx * 0.48f)
        val wheelSlots = if (infiniteLoop && bookCount > 1) WHEEL_VISIBLE_SLOTS else bookCount.coerceIn(1, WHEEL_VISIBLE_SLOTS)

        val transforms = rawSlots.map { slot ->
            when (mode) {
                CarouselMode.ORBIT_RING -> computeOrbitCard(
                    slot = slot,
                    bookCount = bookCount,
                    scrollProgress = scrollProgress,
                    infiniteLoop = infiniteLoop,
                    radiusPx = orbitRadiusPx,
                    focalLengthPx = focalLengthPx,
                    ringSlots = ORBIT_VISIBLE_SLOTS,
                )

                CarouselMode.COVER_FLOW_FLIP -> computeCoverFlowCard(
                    slot = slot,
                    bookCount = bookCount,
                    scrollProgress = scrollProgress,
                    infiniteLoop = infiniteLoop,
                    viewportWidthPx = viewportWidthPx,
                    cardWidthPx = cardWidthPx,
                    velocityLeanDeg = velocityLeanDeg,
                    focalLengthPx = focalLengthPx,
                )

                CarouselMode.CYLINDER_GALLERY -> computeBookWheelCard(
                    slot = slot,
                    bookCount = bookCount,
                    scrollProgress = scrollProgress,
                    infiniteLoop = infiniteLoop,
                    radiusXPx = wheelRadiusXPx,
                    radiusYPx = wheelRadiusYPx,
                    focalLengthPx = focalLengthPx,
                    ringSlots = wheelSlots,
                )
            }
        }

        return transforms.sortedWith(compareBy<CardTransform3D> { it.zPx }.thenBy { -abs(it.relOffset) })
    }

    private fun wrapAngleDeg(deg: Float): Float {
        var a = deg % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    private fun lerp(start: Float, stop: Float, fraction: Float): Float =
        start + (stop - start) * fraction.coerceIn(0f, 1f)
}
