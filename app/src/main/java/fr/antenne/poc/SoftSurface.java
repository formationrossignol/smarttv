package fr.antenne.poc;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Directional soft highlights and inner relief; no live backdrop blur. */
final class SoftSurface extends Drawable {
    private final int base, accent; private final boolean focused; private final float density, radius;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    SoftSurface(int base,int accent,boolean focused,float density,float radius){
        this.base=base;this.accent=accent;this.focused=focused;this.density=density;this.radius=radius;
    }
    @Override public boolean isStateful(){return true;}
    @Override protected boolean onStateChange(int[] state){invalidateSelf();return true;}
    private boolean pressed(){for(int s:getState())if(s==android.R.attr.state_pressed)return true;return false;}
    @Override public void draw(Canvas canvas){
        Rect b=getBounds();float d=density, inset=4*d, r=radius*d;
        RectF rect=new RectF(b.left+inset,b.top+inset,b.right-inset,b.bottom-inset);
        boolean down=pressed();
        paint.setStyle(Paint.Style.FILL);paint.setShader(null);
        // Opposing directional shadows; the inset reserves space so the shadows are not clipped.
        paint.setColor(base);paint.setShadowLayer(3*d,-1.7f*d,-1.7f*d,0x55768399);
        canvas.drawRoundRect(rect,r,r,paint);
        paint.setShadowLayer(3*d,2*d,2*d,0xb0000000);canvas.drawRoundRect(rect,r,r,paint);paint.clearShadowLayer();
        int top=blend(base,focused?accent:0xff556174,focused?.30f:.18f);
        int bottom=blend(base,0xff000000,.32f);
        paint.setShader(new LinearGradient(rect.left,rect.top,rect.right,rect.bottom,
            down?new int[]{bottom,top}:new int[]{top,bottom},null,Shader.TileMode.CLAMP));
        canvas.drawRoundRect(rect,r,r,paint);paint.setShader(null);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth((focused?1.8f:.8f)*d);
        paint.setColor(focused?accent:blend(base,0xff6d7788,.34f));canvas.drawRoundRect(rect,r,r,paint);
        RectF inner=new RectF(rect);inner.inset(d,d);
        paint.setStrokeWidth(.8f*d);
        paint.setShader(new LinearGradient(inner.left,inner.top,inner.right,inner.bottom,0x448c9aaf,0x00000000,Shader.TileMode.CLAMP));
        canvas.drawRoundRect(inner,r-d,r-d,paint);paint.setShader(null);
    }
    private int blend(int a,int b,float f){
        return Color.rgb((int)(Color.red(a)*(1-f)+Color.red(b)*f),(int)(Color.green(a)*(1-f)+Color.green(b)*f),(int)(Color.blue(a)*(1-f)+Color.blue(b)*f));
    }
    @Override public void setAlpha(int a){paint.setAlpha(a);}
    @Override public void setColorFilter(ColorFilter f){paint.setColorFilter(f);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
