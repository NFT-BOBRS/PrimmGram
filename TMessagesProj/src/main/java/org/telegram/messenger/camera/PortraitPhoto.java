package org.telegram.messenger.camera;

import android.graphics.*;

/** Feather a downsampled layer over the outer field, preserving the original center. */
final class PortraitPhoto {
    static void apply(Bitmap source,int level) {
        if (level<=0 || source==null || !source.isMutable()) return;
        int w=source.getWidth(),h=source.getHeight();
        int side=Math.max(1,Math.min(w,h));
        int sample=Math.max(2,side*level/120);
        Bitmap small=Bitmap.createScaledBitmap(source,Math.max(1,w/sample),Math.max(1,h/sample),true);
        if (small==source) return;
        try {
            BitmapShader pixels=new BitmapShader(small,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);
            Matrix scale=new Matrix();
            scale.setScale(w/(float)small.getWidth(),h/(float)small.getHeight());
            pixels.setLocalMatrix(scale);
            RadialGradient mask=new RadialGradient(w*.5f,h*.5f,side*.6f,
                    new int[]{0,0,0xecffffff},new float[]{0,.39f,1},Shader.TileMode.CLAMP);
            Paint brush=new Paint(Paint.FILTER_BITMAP_FLAG);
            brush.setShader(new ComposeShader(mask,pixels,PorterDuff.Mode.SRC_IN));
            new Canvas(source).drawRect(0,0,w,h,brush);
        } finally { small.recycle(); }
    }
}
