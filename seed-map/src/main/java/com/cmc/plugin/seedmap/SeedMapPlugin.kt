package com.cmc.plugin.seedmap

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class SeedMapPlugin : com.cmc.launcher.game.plugin.host.CmcPlugin {

    override fun createView(context: Context): View = SeedMapPanel(context).build()
}

private class SeedMapPanel(private val context: Context) {

    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor()

    private val bridge = runCatching {
        Class.forName("com.cmc.launcher.game.seedmap.SeedMapBridge")
    }.getOrNull()

    private var versions: List<String> = emptyList()
    private var structureNames: List<String> = emptyList()
    private var dimensionNative = intArrayOf(0, -1, 1)
    private val dimensionLabels = arrayOf("主世界", "下界", "末地")

    private var scale = 16
    private var centerX = 0
    private var centerZ = 0
    private var versionIndex = 0
    private var structureIndex = 0
    private var dimensionIndex = 0

    private lateinit var seedInput: EditText
    private lateinit var mapView: ImageView
    private lateinit var statusView: TextView
    private lateinit var scaleView: TextView

    fun build(): View {
        if (bridge == null) {
            return message("种子地图插件需要新版启动器支持（缺少 SeedMapBridge）。")
        }
        versions = invokeStrings("versions")
        structureNames = invokeStrings("structureNames")
        scale = invokeInt("defaultScale", 16)
        versionIndex = (invokeInt("versionCount", versions.size) - 1).coerceAtLeast(0)
        structureIndex = invokeInt("allStructures", 16)

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
            setBackgroundColor(Color.parseColor("#0F1115"))
        }

        val title = TextView(context).apply {
            text = "种子地图"
            setTextColor(Color.parseColor("#E6E9EF"))
            textSize = 18f
        }
        root.addView(title)

        val seedRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 18, 0, 0)
        }
        seedInput = EditText(context).apply {
            hint = "输入世界种子"
            setTextColor(Color.parseColor("#E6E9EF"))
            setHintTextColor(Color.parseColor("#8B93A1"))
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine()
        }
        val generate = Button(context).apply {
            text = "生成"
            setOnClickListener { render() }
        }
        seedRow.addView(seedInput, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        seedRow.addView(generate, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { marginStart = 16 })
        root.addView(seedRow)

        val spinners = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 14, 0, 0)
        }
        spinners.addView(makeSpinner(versions, versionIndex) { versionIndex = it; render() }, weight())
        spinners.addView(makeSpinner(dimensionLabels.toList(), dimensionIndex) {
            dimensionIndex = it
            refreshStructures()
            render()
        }, weight())
        spinners.addView(makeSpinner(structureNames, structureIndex) { structureIndex = it; render() }, weight())
        root.addView(spinners)

        statusView = TextView(context).apply {
            setTextColor(Color.parseColor("#8B93A1"))
            textSize = 12f
            setPadding(0, 10, 0, 10)
        }
        root.addView(statusView)

        mapView = ImageView(context).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(Color.parseColor("#1B1F27"))
        }
        val mapWrap = ScrollView(context).apply { addView(mapView) }
        root.addView(mapWrap, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        val zoomRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 12, 0, 0)
        }
        zoomRow.addView(Button(context).apply {
            text = "－"
            setOnClickListener { scale = invokeNextScale(scale, false); updateScale(); render() }
        })
        zoomRow.addView(Button(context).apply {
            text = "＋"
            setOnClickListener { scale = invokeNextScale(scale, true); updateScale(); render() }
        })
        scaleView = TextView(context).apply {
            setTextColor(Color.parseColor("#8B93A1"))
            setPadding(16, 0, 0, 0)
        }
        zoomRow.addView(scaleView)
        root.addView(zoomRow)

        updateScale()
        return root
    }

    private fun weight() = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
        marginEnd = 10
    }

    private fun updateScale() {
        scaleView.text = "每像素 $scale 格"
    }

    private fun message(text: String): View = TextView(context).apply {
        this.text = text
        setPadding(32, 32, 32, 32)
        setTextColor(Color.parseColor("#E6E9EF"))
    }

    private fun makeSpinner(items: List<String>, selected: Int, onPick: (Int) -> Unit): Spinner {
        val spinner = Spinner(context)
        val safeItems = if (items.isEmpty()) listOf("—") else items
        spinner.adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, safeItems)
        spinner.setSelection(selected.coerceIn(0, safeItems.size - 1), false)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                onPick(position)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        return spinner
    }

    private fun refreshStructures() {
        val options = invokeIntArray("structureOptions", versionIndex, dimensionNative[dimensionIndex])
        if (options != null && options.isNotEmpty()) {
            structureNames = options.map { index ->
                val names = invokeStrings("structureNames")
                names.getOrElse(index) { index.toString() }
            }
            structureIndex = options.first()
        }
    }

    @SuppressLint("SetTextI18n")
    private fun render() {
        val raw = seedInput.text?.toString()?.trim().orEmpty()
        if (raw.isEmpty()) {
            statusView.text = "请输入种子"
            return
        }
        val seed = invokeSeed(raw)
        if (seed == Long.MIN_VALUE) {
            statusView.text = "种子无效"
            return
        }
        statusView.text = "渲染中…"
        val size = invokeInt("defaultSize", 192)
        worker.execute {
            val result = invokeRender(
                seed, versionIndex, structureIndex, centerX, centerZ, scale, dimensionNative[dimensionIndex], size, size
            )
            main.post {
                if (result == null) {
                    statusView.text = "渲染失败"
                    return@post
                }
                val (bitmap, meta, center) = result
                mapView.setImageBitmap(bitmap)
                centerX = center[0]
                centerZ = center[1]
                statusView.text = "中心 X ${center[0]}  Z ${center[1]} · 每像素 ${meta[4]} 格"
            }
        }
    }

    private fun invokeSeed(text: String): Long = runCatching {
        bridge!!.getMethod("parseSeed", String::class.java).invoke(null, text) as Long
    }.getOrDefault(Long.MIN_VALUE)

    private fun invokeStrings(name: String): List<String> = runCatching {
        (bridge!!.getMethod(name).invoke(null) as Array<*>).map { it?.toString().orEmpty() }
    }.getOrDefault(emptyList())

    private fun invokeInt(name: String, fallback: Int): Int = runCatching {
        bridge!!.getMethod(name).invoke(null) as Int
    }.getOrDefault(fallback)

    private fun invokeIntArray(name: String, vararg args: Int): IntArray? = runCatching {
        val types = Array(args.size) { Int::class.javaPrimitiveType!! }
        bridge!!.getMethod(name, *types).invoke(null, *args.toTypedArray()) as IntArray
    }.getOrNull()

    private fun invokeNextScale(current: Int, up: Boolean): Int = runCatching {
        val method = bridge!!.getMethod(
            if (up) "nextScale" else "previousScale",
            Int::class.javaPrimitiveType!!
        )
        method.invoke(null, current) as Int
    }.getOrDefault(current)

    private fun invokeRender(
        seed: Long,
        version: Int,
        structure: Int,
        centerX: Int,
        centerZ: Int,
        scale: Int,
        dimension: Int,
        width: Int,
        height: Int
    ): Triple<Bitmap, IntArray, IntArray>? = runCatching {
        val method = bridge!!.getMethod(
            "render",
            Long::class.javaPrimitiveType!!,
            Int::class.javaPrimitiveType!!,
            Int::class.javaPrimitiveType!!,
            Int::class.javaPrimitiveType!!,
            Int::class.javaPrimitiveType!!,
            Int::class.javaPrimitiveType!!,
            Int::class.javaPrimitiveType!!,
            Int::class.javaPrimitiveType!!,
            Int::class.javaPrimitiveType!!
        )
        val raw = method.invoke(
            null, seed, version, structure, centerX, centerZ, scale, dimension, width, height
        ) as? Array<*> ?: return null

        val pixels = raw[0] as ByteArray
        val meta = raw[3] as IntArray
        val center = raw[4] as IntArray
        val bitmap = Bitmap.createBitmap(meta[0], meta[1], Bitmap.Config.ARGB_8888)
        bitmap.copyPixelsFromBuffer(java.nio.ByteBuffer.wrap(pixels))
        Triple(bitmap, meta, center)
    }.getOrNull()
}