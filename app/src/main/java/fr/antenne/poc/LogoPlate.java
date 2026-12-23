package fr.antenne.poc;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Displays a logo without recolouring, using a contrasting inset plaque when needed. */
final class LogoPlate extends Drawable {
    private final Bitmap logo; private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final boolean lightPlate;
    LogoPlate(Bitmap logo,int width,int height){
        this.logo=logo;setBounds(0,0,width,height);
        int n=0,dark=0;
        for(int y=0;y<logo.getHeight();y+=Math.max(1,logo.getHeight()/20))
            for(int x=0;x<logo.getWidth();x+=Math.max(1,logo.getWidth()/40)){
                int c=logo.getPixel(x,y); if(Color.alpha(c)<100)continue;n++;
                if((Color.red(c)*.2126+Color.green(c)*.7152+Color.blue(c)*.0722)<100)dark++;
            }
        lightPlate=n>0&&dark>n*.60;
    }
    @Override public void draw(Canvas c){
        Rect b=getBounds();float inset=Math.min(b.width(),b.height())*.11f;
        p.setColor(lightPlate?0xffe6e9ef:0xff202530);
        c.drawRoundRect(new RectF(b),inset*1.6f,inset*1.6f,p);
        float s=Math.min((b.width()-inset*2)/logo.getWidth(),(b.height()-inset*2)/logo.getHeight());
        float w=logo.getWidth()*s,h=logo.getHeight()*s;
        RectF dest=new RectF(b.exactCenterX()-w/2,b.exactCenterY()-h/2,b.exactCenterX()+w/2,b.exactCenterY()+h/2);
        p.setColor(Color.WHITE);c.drawBitmap(logo,null,dest,p);
    }
    @Override public void setAlpha(int a){p.setAlpha(a);}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
