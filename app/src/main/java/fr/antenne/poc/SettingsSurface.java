package fr.antenne.poc;
import android.graphics.*;
import android.graphics.drawable.Drawable;
/** Small integrated utility control, with a centered settings gear. */
final class SettingsSurface extends Drawable {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private final boolean focused;
    SettingsSurface(float density,boolean focused){d=density;this.focused=focused;}
    @Override public void draw(Canvas c){
        Rect b=getBounds();float x=b.exactCenterX(),y=b.exactCenterY(),r=Math.min(b.width(),b.height())/2f-2*d;
        p.setColor(focused?0x66444c5a:0x00000000);p.setStyle(Paint.Style.FILL);c.drawCircle(x,y,r,p);
        if(focused){p.setColor(0xffdfbe82);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f*d);c.drawCircle(x,y,r,p);}
        p.setColor(focused?0xffdfbe82:0xffd5dce7);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.55f*d);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        Path gear=new Path();
        for(int i=0;i<32;i++){
            double a=2*Math.PI*i/32;
            float radius=(i%4==0||i%4==3?7.1f:9.1f)*d;
            float px=x+(float)Math.cos(a)*radius,py=y+(float)Math.sin(a)*radius;
            if(i==0)gear.moveTo(px,py);else gear.lineTo(px,py);
        }
        gear.close();c.drawPath(gear,p);c.drawCircle(x,y,3.2f*d,p);
    }
    @Override public void setAlpha(int a){p.setAlpha(a);}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
