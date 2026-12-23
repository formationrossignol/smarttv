package fr.antenne.poc;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Original open A monogram with a cyan signal dot; shared with launcher assets. */
final class BrandMark extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    BrandMark(Context context){super(context);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        float scale=Math.min(getWidth(),getHeight())/36f;
        c.save();c.translate((getWidth()-36*scale)/2,(getHeight()-36*scale)/2);c.scale(scale,scale);
        p.setColor(0xffeff3f8);p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(3.1f);
        Path a=new Path();a.moveTo(5,30);a.lineTo(17,5);a.lineTo(29,30);
        c.drawPath(a,p);
        p.setColor(0xff76dcf5);c.drawLine(10.5f,21,24,21,p);
        p.setStyle(Paint.Style.FILL);c.drawCircle(30,7,3.2f,p);
        c.restore();
    }
}
