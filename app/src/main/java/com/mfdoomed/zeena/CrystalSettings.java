package com.mfdoomed.zeena;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;

public final class CrystalSettings
    extends LinearLayout {

    private final Appearance appearance;
    private final Runnable refresh;

    private int dp(float n) {
        return Math.round(n * getResources()
            .getDisplayMetrics().density);
    }

    private TextView label(String value, int size) {
        TextView t = new TextView(getContext());
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(Color.WHITE);
        t.setPadding(0,dp(8),0,dp(8));
        return t;
    }

    public CrystalSettings(
        Context context,
        Appearance appearance,
        Runnable refresh
    ) {
        super(context);

        this.appearance = appearance;
        this.refresh = refresh;

        setOrientation(VERTICAL);
        setPadding(dp(18),dp(12),dp(18),dp(18));

        rebuild();
    }


    private void slider(
        String name,int max,int value,
        java.util.function.IntConsumer setter
    ) {

        TextView title=label(name+": "+value,14);
        addView(title);

        SeekBar bar=new SeekBar(getContext());
        bar.setMax(max);
        bar.setProgress(value);

        bar.setProgressTintList(
            android.content.res.ColorStateList.valueOf(
                appearance.accent()));

        bar.setThumbTintList(
            android.content.res.ColorStateList.valueOf(
                appearance.accent()));

        bar.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {

                public void onProgressChanged(
                    SeekBar b,int v,boolean user
                ) {
                    title.setText(name+": "+v);
                }

                public void onStartTrackingTouch(
                    SeekBar b) {}

                public void onStopTrackingTouch(
                    SeekBar b
                ) {
                    setter.accept(b.getProgress());
                    refresh.run();
                }
            });

        addView(bar);
    }

    public void rebuild() {
        removeAllViews();

        setBackground(
            appearance.glass(dp(24),dp(1),false)
        );

        addView(label("Settings",25));
        addView(label("Appearance",18));
        addView(label(
            "Personalise your Zeena experience",13
        ));

        for(int row=0;row<2;row++) {

            LinearLayout line =
                new LinearLayout(getContext());

            line.setGravity(Gravity.CENTER);

            for(int column=0;column<4;column++) {

                final int index=row*4+column;

                LinearLayout cell =
                    new LinearLayout(getContext());

                cell.setOrientation(VERTICAL);
                cell.setGravity(Gravity.CENTER);

                TextView swatch =
                    label("●",32);

                swatch.setGravity(Gravity.CENTER);
                swatch.setTextColor(Color.parseColor(
                    Appearance.COLORS[index]
                ));

                swatch.setContentDescription(
                    Appearance.NAMES[index]
                );

                swatch.setBackground(
                    appearance.glass(
                        dp(28),dp(1),
                        appearance.accent()
                        == Color.parseColor(
                            Appearance.COLORS[index])
                    )
                );

                cell.addView(swatch,
                    new LayoutParams(dp(52),dp(52)));

                TextView name=label(
                    Appearance.NAMES[index],10
                );

                name.setGravity(Gravity.CENTER);
                cell.addView(name);

                cell.setOnClickListener(v -> {
                    appearance.select(index);
                    refresh.run();
                    rebuild();
                });

                line.addView(cell,
                    new LayoutParams(0,-2,1));
            }

            addView(line);
        }

        addView(label("Custom accent colour",15));

        LinearLayout custom =
            new LinearLayout(getContext());

        EditText hex = new EditText(getContext());
        hex.setSingleLine(true);
        hex.setTextColor(Color.WHITE);
        hex.setText(String.format(
            "#%06X",
            appearance.accent() & 0xFFFFFF
        ));

        Button apply = new Button(getContext());
        apply.setText("Apply");
        apply.setAllCaps(false);
        apply.setTextColor(Color.WHITE);
        apply.setBackground(
            appearance.glass(dp(18),dp(1),true)
        );

        custom.addView(hex,
            new LayoutParams(0,-2,1));
        custom.addView(apply,
            new LayoutParams(dp(80),dp(44)));

        addView(custom);

        apply.setOnClickListener(v -> {
            String value=hex.getText()
                .toString().trim();

            if(!value.matches("#[0-9a-fA-F]{6}")) {
                hex.setError("Use #RRGGBB");
                return;
            }

            appearance.custom(value);
            refresh.run();
            rebuild();
        });

        addView(label("Glass material",18));

        TextView frostLabel = label(
            "Frost intensity: "+appearance.frost()+"%",14);

        addView(frostLabel);

        SeekBar frost = new SeekBar(getContext());
        frost.setMax(100);
        frost.setProgress(appearance.frost());

        frost.setProgressTintList(
            android.content.res.ColorStateList.valueOf(
                appearance.accent()));

        frost.setThumbTintList(
            android.content.res.ColorStateList.valueOf(
                appearance.accent()));

        frost.setOnSeekBarChangeListener(
            new SeekBar.OnSeekBarChangeListener() {

                public void onProgressChanged(
                    SeekBar bar,int value,boolean user) {

                    frostLabel.setText(
                        "Frost intensity: "+value+"%");
                }

                public void onStartTrackingTouch(
                    SeekBar bar) {}

                public void onStopTrackingTouch(
                    SeekBar bar) {

                    appearance.frost(bar.getProgress());

                    setBackground(
                        appearance.glass(dp(24),dp(1),false));

                    refresh.run();
                }
            }
        );

        addView(frost);

        addView(label(
            "Adjust glass surface opacity",12));

        addView(label("Project Velocity",18));

        String[] profiles={
            "Efficiency",
            "Adaptive",
            "Ultra Visuals"
        };

        for(int i=0;i<profiles.length;i++) {

            final int profile=i;

            Button choice=new Button(getContext());

            choice.setText(
                (appearance.performance()==i
                    ?"Selected: ":"")
                +profiles[i]);

            choice.setAllCaps(false);
            choice.setTextColor(Color.WHITE);

            choice.setBackground(
                appearance.glass(dp(18),dp(1),
                    appearance.performance()==i));

            choice.setOnClickListener(v -> {
                appearance.performance(profile);
                refresh.run();
                rebuild();
            });

            addView(choice);
        }

        addView(label(
            "Decorative animations pause during AI generation.",
            12));

        TextView diagnostic=label(
            Velocity.diagnostics(
                getContext(),appearance),13);

        addView(diagnostic);

        Button check=new Button(getContext());
        check.setText("Refresh performance diagnostics");
        check.setAllCaps(false);
        check.setTextColor(Color.WHITE);

        check.setBackground(
            appearance.glass(dp(18),dp(1),false));

        check.setOnClickListener(v ->
            diagnostic.setText(
                Velocity.diagnostics(
                    getContext(),appearance)));

        addView(check);

        addView(label("Motion",18));

        Switch motion = new Switch(getContext());
        motion.setText("Fluid animations");
        motion.setTextColor(Color.WHITE);
        motion.setChecked(appearance.motion());

        motion.setThumbTintList(
            android.content.res.ColorStateList.valueOf(
                appearance.accent()));

        motion.setTrackTintList(
            android.content.res.ColorStateList.valueOf(
                Appearance.mix(
                    appearance.accent(),Color.BLACK,0.45f)));

        motion.setOnCheckedChangeListener(
            (button,checked) -> {
                appearance.motion(checked);
                refresh.run();
            }
        );

        addView(motion);


        addView(label("Project Aurora",18));

        Switch aurora=new Switch(getContext());
        aurora.setText("Animated atmosphere");
        aurora.setTextColor(Color.WHITE);
        aurora.setChecked(appearance.auroraMotion());

        aurora.setOnCheckedChangeListener((b,v) -> {
            appearance.auroraMotion(v);
            refresh.run();
        });

        addView(aurora);

        slider("Particle density",80,
            appearance.particles(),
            appearance::particles);

        slider("Lighting intensity",100,
            appearance.auroraIntensity(),
            appearance::auroraIntensity);

        slider("Animation speed",100,
            appearance.auroraSpeed(),
            appearance::auroraSpeed);

        addView(label(
            "Adaptive rendering during AI generation",
            12));

        addView(label("Intelligence",18));
        addView(label(
            EngineRouter.name(getContext()) + " · Local AI",13
        ));
        addView(label(
            "Standalone processing · Offline",13
        ));

        Button model = new Button(getContext());
        model.setText("Select AI model");
        model.setAllCaps(false);
        model.setTextColor(Color.WHITE);
        model.setBackground(
            appearance.glass(dp(18),dp(1),true)
        );
        model.setOnClickListener(v -> {
            if (getContext() instanceof MainActivity) {
                ((MainActivity)getContext()).chooseEngine();
            }
        });
        addView(model);
        addView(label("Zeena Mobile V0.8.1",12));
    }
}
