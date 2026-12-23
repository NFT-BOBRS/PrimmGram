package org.telegram.messenger.camera;

import android.animation.ValueAnimator;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;
import java.util.Locale;
import com.primmgram.design.DesignEngine;
import com.primmgram.design.DesignSystem;
import static org.telegram.messenger.camera.ProOptions.Key.*;
import static org.telegram.messenger.camera.ProOptions.tr;

/** Compact controls deliberately kept outside the recorded texture. */
public final class ProPanel extends LinearLayout {
    private final CameraView camera;
    private final TextView settings, zoom;
    private ValueAnimator animator;
    private CameraSession previous;
    private int px(int dp) { return Math.round(dp*getResources().getDisplayMetrics().density); }

    ProPanel(CameraView view) {
        super(view.getContext());
        camera=view;
        setOrientation(HORIZONTAL);
        setGravity(Gravity.CENTER);
        settings=chip("PRO");
        zoom=chip("1×");
        settings.setOnClickListener(v -> showControls());
        zoom.setOnClickListener(v -> zoom());
        settings.setContentDescription(tr("Настроить камеру","Camera controls"));
        zoom.setContentDescription(tr("Изменить масштаб","Change zoom"));
    }

    private TextView chip(String label) {
        TextView t=new TextView(getContext());
        DesignSystem style=DesignEngine.system();
        boolean pixel=style==DesignSystem.PIXEL;
        boolean glass=style==DesignSystem.LIQUID_GLASS;
        boolean prism=style==DesignSystem.PRISM;
        GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                prism ? new int[]{0xef55368c,0xed18586c} : glass ? new int[]{0xb3445264,0xb5212634} :
                pixel ? new int[]{0xf1241f38,0xf1241f38} : new int[]{0xd322252d,0xe012141b});
        bg.setCornerRadius(px(pixel ? 3 : style==DesignSystem.CLASSIC ? 10 : 24));
        bg.setStroke(px(pixel ? 2 : 1),pixel ? 0xffc7ffa0 : glass ? 0x99ffffff : 0x42ffffff);
        t.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x55ffffff),bg,null));
        t.setGravity(Gravity.CENTER);
        t.setTextColor(pixel ? 0xffc7ffa0 : style==DesignSystem.MATERIAL3_EXPRESSIVE ? 0xffe6dcff : Color.WHITE);
        t.setTextSize(12);
        t.setTypeface(pixel ? Typeface.MONOSPACE : Typeface.DEFAULT, Typeface.BOLD);
        t.setText(label);
        t.setMaxLines(2);
        t.setPadding(px(12),0,px(12),0);
        t.setMinimumWidth(px(48));
        LayoutParams lp=new LayoutParams(-2,px(46));
        lp.setMargins(px(3),0,px(3),0);
        addView(t,lp);
        return t;
    }

    private CameraSession current() {
        CameraSessionWrapper w=camera.getCameraSession();
        return w==null ? null : w.camera1Session;
    }
    private final Runnable tick=new Runnable() {
        @Override public void run() {
            if (!isAttachedToWindow()) return;
            CameraSession s=current();
            if (isShown() && s!=null && s.isInitied()) {
                FastCamera f=s.fastCamera;
                boolean diag=DIAGNOSTICS.on();
                String output=s.output.isEmpty() ? s.previewSize.toString() : s.output;
                settings.setText(diag ? output+"\n"+ProOptions.rate(s.meter.fps(System.nanoTime()))+" FPS" :
                        (s.isVideo ? output : "PRO  ·  "+(s.captureMode==0 ? tr("База","Basic") :
                                s.captureMode==2 && (f==null || f.supportsFast()) ? "≤60" : "≤30")));
                zoom.setVisibility(f!=null && !camera.isDual() && !f.controls.tuningRejected && f.controls.maxZoom>1 ? VISIBLE : GONE);
                if (f!=null) zoom.setText(String.format(Locale.US,"%.1f×",f.controls.ratio));
                if (s!=previous) {
                    previous=s;
                    setAlpha(.3f);
                    animate().alpha(1).setDuration(220).start();
                }
            }
            postDelayed(this,550);
        }
    };
    @Override protected void onAttachedToWindow() { super.onAttachedToWindow(); post(tick); }
    @Override protected void onDetachedFromWindow() {
        removeCallbacks(tick);
        if (animator!=null) animator.cancel();
        previous=null;
        super.onDetachedFromWindow();
    }

    private void zoom() {
        CameraSession s=current();
        FastCamera f=s==null ? null : s.fastCamera;
        if (f==null || camera.isDual()) return;
        ProControls c=f.controls;
        ArrayList<Float> ratios=new ArrayList<>();
        if (c.minZoom<1) ratios.add(Math.max(.5f,c.minZoom));
        for (float v:new float[]{1,2,3,5,10}) if (v<=c.maxZoom) ratios.add(v);
        String[] labels=new String[ratios.size()];
        for (int i=0;i<labels.length;i++) labels[i]=String.format(Locale.US,"%.1f×",ratios.get(i));
        new AlertDialog.Builder(getContext()).setTitle(tr("Масштаб · объектив выбирает телефон","Zoom · automatic lens"))
                .setItems(labels,(d,i)-> {
                    if (current()!=s || s.fastCamera!=f) return;
                    zoom.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                    if (animator!=null) animator.cancel();
                    animator=ValueAnimator.ofFloat(c.ratio,ratios.get(i));
                    animator.setDuration(300);
                    animator.addUpdateListener(a -> {
                        if (current()!=s || s.fastCamera!=f) return;
                        c.ratio=(Float)a.getAnimatedValue();
                        f.update();
                    });
                    animator.start();
                }).show();
    }

    private void showControls() {
        CameraSession s=current();
        if (s==null || !s.isInitied()) return;
        FastCamera f=s.fastCamera;
        ProControls c=f==null ? null : f.controls;
        Sheet panel=new Sheet(getContext());
        panel.note(Build.MANUFACTURER+" "+Build.MODEL+"  ·  "+(f==null ? "Camera1" : "Camera2 "+c.physical)
                +"\n"+tr("Предпросмотр","Preview")+"  "+s.previewSize+"  ·  "+ProOptions.rate(s.meter.fps(System.nanoTime()))+" FPS"
                +"\n"+tr("Запись","Recording")+"  "+(s.output.isEmpty() ? "—" : s.output)
                +"\n"+tr("Нагрев","Thermal state")+"  "+ProOptions.thermal()
                +(c==null ? "" : "\n"+tr("Стабилизация","Stabilization")+"  "+(c.stabilized ? tr("Вкл","On") : "—")));
        panel.toggle(tr("Счётчик FPS","Preview FPS"),DIAGNOSTICS,null);
        if (!s.isVideo && !camera.isDual()) {
            panel.choice(tr("Качество","Quality"),new String[]{tr("Базовый","Basic"),"30 FPS","60 FPS"},CaptureSettings.requested(),n -> {
                if (current()!=s || s.isVideo) return;
                CaptureSettings.set(n);
                panel.dialog.dismiss();
                camera.resetCamera();
            });
            if (f!=null && f.uhd) panel.toggle("4K UHD",UHD,null);
            if (f!=null && f.hdr) panel.toggle("HDR · HLG 10-bit",HDR,null);
            if (f!=null && (f.uhd||f.hdr)) panel.note(tr("4K и HDR используют один поток камеры без портретного фильтра. При несовместимости запись вернётся к SDR.","4K and HDR use one camera stream without portrait effects. Unsupported combinations fall back to SDR."));
            if (s.captureMode != CapturePolicy.COMPATIBLE) panel.choice(tr("Портрет · мягкие края","Portrait · soft edges"),levels(),PORTRAIT.get(),PORTRAIT::set);
        }
        if (f!=null) {
            if (c.tuningRejected) panel.note(tr("Камера отклонила параметры. Включено авто.","Controls rejected. Using automatic settings."));
            if (c.videoStabilization || c.optical) panel.toggle(tr("Стабилизация","Stabilization"),STABILIZE,f::update);
            if (c.night && !s.isVideo) panel.toggle(tr("Ночная съёмка · до 30 FPS","Night · up to 30 FPS"),NIGHT,f::update);
            if (c.manual) {
                panel.choice("ISO",new String[]{"Auto","100","200","400","800","1600","3200"},
                        index(new int[]{0,100,200,400,800,1600,3200},c.iso),i->{c.iso=new int[]{0,100,200,400,800,1600,3200}[i]; f.update();});
                int[] denominators={0,30,60,125,250,500,1000};
                panel.choice(tr("Выдержка","Shutter"),new String[]{"Auto","1/30","1/60","1/125","1/250","1/500","1/1000"},
                        index(denominators,c.exposure==0 ? 0 : (int)(1_000_000_000L/c.exposure)),
                        i->{c.exposure=i==0 ? 0 : 1_000_000_000L/denominators[i]; f.update();});
                panel.note(tr("Ручная экспозиция отключает автоэкспозицию. Для второго параметра по умолчанию используются ISO 400 или 1/100 с. Диапазон ограничен камерой и FPS.","Manual exposure uses ISO 400 or 1/100 s for the unset value. Camera and frame rate limits apply."));
            }
            if (c.whiteModes!=null) {
                String[] names={"","Auto",tr("Лампа","Tungsten"),tr("Люминесцентный","Fluorescent"),tr("Тёплый","Warm"),tr("Солнце","Daylight"),tr("Облачно","Cloudy"),tr("Сумерки","Twilight"),tr("Тень","Shade")};
                ArrayList<Integer> ids=new ArrayList<>();
                ArrayList<String> labels=new ArrayList<>();
                for (int id:c.whiteModes) if (id>0 && id<names.length) { ids.add(id); labels.add(names[id]); }
                if (ids.size()>1) panel.choice(tr("Баланс белого","White balance"),labels.toArray(new String[0]),ids.indexOf(c.white),i->{c.white=ids.get(i);f.update();});
            }
            if (c.diopters>0) panel.choice(tr("Фокус","Focus"),new String[]{"Auto","∞","25%","50%","75%","100%"},c.focus<0 ? 0 : 1+Math.round(4*c.focus/c.diopters),i->{c.focus=i==0 ? -1 : c.diopters*(i-1)/4;f.update();});
            panel.button(tr("Сбросить ручные настройки","Reset manual controls"),()->{c.reset(); f.update(); panel.dialog.dismiss();});
        }
        panel.show("PrimmCamera");
    }
    private static int index(int[] values,int x) {
        for (int i=0;i<values.length;i++) if (values[i]==x) return i;
        return 0;
    }
    private static String[] levels() { return new String[]{tr("Выкл","Off"),"1","2","3"}; }
    public static void settings(Context context) {
        Sheet p=new Sheet(context);
        p.note(tr("Кружки","Video messages"));
        p.choice(tr("Таймер","Timer"),new String[]{tr("Выкл","Off"),"3 s","5 s","10 s"},TIMER.get(),TIMER::set);
        p.choice(tr("Размытие краёв","Edge blur"),levels(),ROUND_BLUR.get(),ROUND_BLUR::set);
        p.choice(tr("Подсветка лица","Center light"),levels(),ROUND_LIGHT.get(),ROUND_LIGHT::set);
        p.toggle(tr("Подавление шума микрофона","Microphone noise suppression"),ROUND_NOISE,null);
        p.note(tr("Чаты и медиа","Chats and media"));
        p.toggle(tr("Фото без сжатия по умолчанию","Original photos by default"),ORIGINAL,null);
        p.note(tr("Неотредактированные фото отправляются файлами и могут содержать координаты съёмки.","Original files may contain location metadata."));
        p.toggle(tr("Глубина обоев студии","Studio wallpaper depth"),DEPTH,null);
        p.choice(tr("Анимация отправки","Send animation"),new String[]{tr("Обычная","Default"),tr("Полёт","Flight"),tr("Пружина","Spring")},SEND.get(),SEND::set);
        p.show("PrimmGram 1.1");
    }
    private interface Choice { void set(int i); }
    private static final class Sheet {
        final Context context;
        final ScrollView scroll;
        final LinearLayout body;
        AlertDialog dialog;
        Sheet(Context context) {
            this.context=context;
            scroll=new ScrollView(context);
            body=new LinearLayout(context);
            body.setOrientation(VERTICAL);
            int pad=Math.round(context.getResources().getDisplayMetrics().density*20);
            body.setPadding(pad,pad/2,pad,pad/2);
            scroll.addView(body);
        }
        void note(String label) {
            TextView t=new TextView(context);
            t.setText(label);t.setTextSize(14);t.setPadding(0,14,0,14);
            body.addView(t,-1,-2);
        }
        void toggle(String label,ProOptions.Key option,Runnable changed) {
            Switch t=new Switch(context);
            t.setText(label);t.setChecked(option.on());
            t.setMinHeight(Math.round(52*context.getResources().getDisplayMetrics().density));
            t.setOnCheckedChangeListener((v,on)->{option.set(on ? 1 : 0);if(changed!=null)changed.run();});
            body.addView(t,-1,-2);
        }
        void button(String text,Runnable action) {
            Button b=new Button(context);
            b.setText(text);b.setAllCaps(false);b.setOnClickListener(v->action.run());body.addView(b,-1,-2);
        }
        void choice(String label,String[] values,int selected,Choice listener) {
            Button b=new Button(context);b.setAllCaps(false);
            b.setText(label+"  ·  "+values[Math.max(0,Math.min(selected,values.length-1))]);
            b.setOnClickListener(v->new AlertDialog.Builder(context).setTitle(label)
                    .setItems(values,(d,i)->{b.setText(label+"  ·  "+values[i]);listener.set(i);}).show());
            body.addView(b,-1,-2);
        }
        void show(String title) {
            dialog=new AlertDialog.Builder(context).setTitle(title).setView(scroll).setPositiveButton(android.R.string.ok,null).show();
        }
    }
}
