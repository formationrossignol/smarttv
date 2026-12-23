package fr.antenne.poc;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Original simple consistent line icons; no external font or icon dependency. */
final class UiIcon extends Drawable {
    private final String kind; private final int size; private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    UiIcon(String kind,int color,int size){this.kind=kind;this.size=size;p.setColor(color);setBounds(0,0,size,size);}
    @Override public void draw(Canvas c){
        c.save();c.translate(getBounds().left,getBounds().top);
        c.scale(getBounds().width()/24f,getBounds().height()/24f);
        p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        switch(kind){
            case "Favori plein":
            case "Favoris":
            case "Favori":
                Path star=new Path();
                for(int i=0;i<10;i++){double a=-Math.PI/2+i*Math.PI/5;float r=i%2==0?10:4.7f;float x=12+(float)Math.cos(a)*r,y=12+(float)Math.sin(a)*r;if(i==0)star.moveTo(x,y);else star.lineTo(x,y);}star.close();if(kind.equals("Favori plein"))p.setStyle(Paint.Style.FILL);c.drawPath(star,p);break;
            case "Web":
                c.drawCircle(12,12,9,p);c.drawOval(8,3,16,21,p);c.drawLine(3,12,21,12,p);break;
            case "Store":
                c.drawRoundRect(4,8,20,21,2,2,p);c.drawArc(8,3,16,13,180,180,false,p);break;
            case "Motion":
                c.drawLine(4,8,15,8,p);c.drawLine(8,12,20,12,p);c.drawLine(4,16,15,16,p);
                c.drawLine(16,5,20,8,p);c.drawLine(20,8,16,11,p);break;
            case "Pause":
                c.drawLine(9,5,9,19,p);c.drawLine(15,5,15,19,p);break;
            case "Retour":
                c.drawLine(20,12,4,12,p);c.drawLine(4,12,10,6,p);c.drawLine(4,12,10,18,p);break;
            case "Info":
                c.drawCircle(12,12,9,p);c.drawLine(12,11,12,17,p);c.drawCircle(12,7,0.6f,p);break;
            case "Direct":
                c.drawRoundRect(3,5,21,18,3,3,p);c.drawLine(8,21,16,21,p);
                c.drawLine(12,18,12,21,p);break;
            case "Configurer":
            case "Sources":
                c.drawLine(4,6,20,6,p);c.drawLine(4,12,20,12,p);c.drawLine(4,18,20,18,p);
                c.drawCircle(8,6,2,p);c.drawCircle(15,12,2,p);c.drawCircle(10,18,2,p);break;
            case "Guide TV":
                c.drawRoundRect(3,5,21,21,3,3,p);c.drawLine(3,10,21,10,p);
                c.drawLine(8,3,8,7,p);c.drawLine(16,3,16,7,p);
                c.drawLine(7,14,10,14,p);c.drawLine(14,14,17,14,p);c.drawLine(7,17,10,17,p);break;
            case "Laboratoire":
                Path f=new Path();f.moveTo(9,3);f.lineTo(15,3);f.moveTo(10,3);f.lineTo(10,10);f.lineTo(4,19);
                f.quadTo(3,21,6,21);f.lineTo(18,21);f.quadTo(21,21,20,19);f.lineTo(14,10);f.lineTo(14,3);c.drawPath(f,p);c.drawLine(7,15,17,15,p);break;
            case "Plein écran":
                Path e=new Path();e.moveTo(3,9);e.lineTo(3,3);e.lineTo(9,3);
                e.moveTo(15,3);e.lineTo(21,3);e.lineTo(21,9);
                e.moveTo(3,15);e.lineTo(3,21);e.lineTo(9,21);
                e.moveTo(15,21);e.lineTo(21,21);e.lineTo(21,15);c.drawPath(e,p);break;
            default:
                Path play=new Path();play.moveTo(8,4);play.lineTo(20,12);play.lineTo(8,20);play.close();c.drawPath(play,p);
        }
        c.restore();
    }
    @Override public int getIntrinsicWidth(){return size;}
    @Override public int getIntrinsicHeight(){return size;}
    @Override public void setAlpha(int a){p.setAlpha(a);}
    @Override public void setColorFilter(ColorFilter f){p.setColorFilter(f);}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
