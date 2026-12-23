package fr.antenne.poc;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** A quiet focus cue: a translucent optical surface and a short champagne line.
 *  No live blur, bitmap shadows or extra layers on the unfocused rail. */
final class OpticalSurface extends Drawable {
    private static final int GOLD=0xffdfbe82;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float d;
    private final boolean selected,focused,rail;
    OpticalSurface(float density,boolean selected,boolean focused,boolean rail){
        d=density;this.selected=selected;this.focused=focused;this.rail=rail;
    }
    @Override public void draw(Canvas canvas){
        if(!selected&&!focused)return;
        Rect b=getBounds();
        float left=b.left+2*d,right=b.right-2*d,top=b.top+2*d,bottom=b.bottom-2*d;
        if(focused){
            p.setStyle(Paint.Style.FILL);
            p.setShader(new LinearGradient(left,top,right,bottom,new int[]{0x553f4652,0x33101821},null,Shader.TileMode.CLAMP));
            canvas.drawRoundRect(left,top,right,bottom-(rail?3*d:1*d),9*d,9*d,p);
            p.setShader(null);
        }
        float length=(rail?35:22)*d;
        float center=b.exactCenterX(), y=bottom-(rail?3:2)*d;
        p.setColor(GOLD);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth((focused?2.5f:1.6f)*d);p.setStrokeCap(Paint.Cap.ROUND);
        canvas.drawLine(center-length/2,y,center+length/2,y,p);
    }
    @Override public void setAlpha(int a){p.setAlpha(a);}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
