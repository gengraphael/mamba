import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.widget.RelativeLayout

class EasyLineView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    val layoutParams = RelativeLayout.LayoutParams(
        RelativeLayout.LayoutParams.MATCH_PARENT,
        RelativeLayout.LayoutParams.MATCH_PARENT
    )

    private val paint = Paint().apply {
        color = android.graphics.Color.BLACK
        strokeWidth = 10f // 10dp
        isAntiAlias = true
    }

    var coords: MutableList<Int> = mutableListOf()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawLine(coords[0].toFloat(), coords[1].toFloat(), coords[2].toFloat(), coords[3].toFloat(), paint)
    }
}