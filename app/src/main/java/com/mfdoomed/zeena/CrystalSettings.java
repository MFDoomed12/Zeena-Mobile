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

        if(page==0) {
            addView(label("Settings",25));
            String[] names={"Appearance","Intelligence","Performance","Animations","About Zeena","Personalisation","Project Nexus"};
            String[] descriptions={"Colours, themes and glass","Local models and imports","Project Velocity","Atmosphere and motion","Version and development history","Choose how Zeena speaks with you","Secure desktop connectivity"};
            for(int i=0;i<names.length;i++){final int target=i+1; tile(names[i]+"\n"+descriptions[i],()->open(target));}
        } else {
            tile("‹ Back to settings",()->open(0));
            switch(page){case 1: appearancePage(); break;case 2: intelligencePage();break;case 3: performancePage();break;case 4: motionPage();break;case 5: aboutPage();break;case 6: identityPage();break;case 7: nexusPage();break;}
        }
        GlassMotion.styleControls(this,appearance);
        GlassMotion.bindTree(this,appearance);
    }
    private int page=0;
    private void open(int value){page=value;rebuild(); if(getParent() instanceof ScrollView)((ScrollView)getParent()).scrollTo(0,0);}
    private void tile(String name,Runnable action){Button b=new Button(getContext());b.setText(name);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setPadding(dp(16),dp(14),dp(16),dp(14));b.setBackground(appearance.glass(dp(24),dp(1),false));LayoutParams lp=new LayoutParams(-1,-2);lp.bottomMargin=dp(10);addView(b,lp);b.setOnClickListener(v->action.run());}
    private void appearancePage(){
        addView(label("Appearance",20));
        addView(label(
            appearance.collection()==3?"Choose your Hashira":"Accent colour",13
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

                int colour=Color.parseColor(
                    Appearance.COLORS[index]);

                CrystalSphere swatch=
                    new CrystalSphere(
                        getContext(),colour,
                        appearance.accent()==colour);

                swatch.setContentDescription(
                    (appearance.collection()==3?Nichirin.SHORT[index]:Appearance.NAMES[index]));

                cell.addView(swatch,
                    new LayoutParams(dp(60),dp(60)));

                TextView name=label(
                    (appearance.collection()==3?Nichirin.SHORT[index]:Appearance.NAMES[index]),10
                );

                name.setGravity(Gravity.CENTER);
                name.setPadding(0,dp(3),0,dp(8));
                cell.addView(name);

                cell.setOnClickListener(v -> {
                    appearance.select(index);
                    refresh.run();
                    rebuild();
                });

                line.addView(cell,
                    new LayoutParams(0,-2,1));
            }

            LinearLayout.LayoutParams rowParams=
                new LayoutParams(-1,-2);

            rowParams.bottomMargin=dp(8);

            addView(line,rowParams);
        }

        if(appearance.collection()!=3){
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

        }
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

        addView(label("Theme collection",18));
        String[] collections={"Classic", "Nature", "None", "Demon Slayer"};
        for(int i=0;i<collections.length;i++) {
            final int choice=i;
            Button b=new Button(getContext()); b.setAllCaps(false); b.setTextColor(Color.WHITE);
            b.setText((appearance.collection()==i?"Selected: ":"")+collections[i]);
            b.setBackground(appearance.glass(dp(18),dp(1),appearance.collection()==i));
            b.setOnClickListener(v->{appearance.collection(choice);refresh.run();rebuild();}); addView(b);
        }
        if(appearance.collection()==1) {
            Button variant=new Button(getContext()); variant.setAllCaps(false); variant.setTextColor(Color.WHITE);
            String[] names=Eden.NAMES;
            variant.setText("Nature: "+(appearance.variant()<0?"Automatic":names[appearance.variant()]));
            variant.setBackground(appearance.glass(dp(18),dp(1),false));
            variant.setOnClickListener(v->{
                String[] options=new String[names.length+1]; options[0]="Automatic (match accent)";
                System.arraycopy(names,0,options,1,names.length);
                GlassMotion.dialog(getContext(),appearance).setTitle("Nature variant")
                    .setSingleChoiceItems(options,appearance.variant()+1,(dialog,index)->{
                        appearance.variant(index-1);dialog.dismiss();refresh.run();rebuild();
                    }).setNegativeButton("Cancel",null).show();
            }); addView(variant);
            slider("Nature opacity",100,appearance.natureOpacity(),appearance::natureOpacity);
            Switch awakening=new Switch(getContext()); awakening.setText("Nature on startup"); awakening.setTextColor(Color.WHITE);
            awakening.setChecked(appearance.natureStartup());
            awakening.setOnCheckedChangeListener((b,v)->{appearance.natureStartup(v);refresh.run();}); addView(awakening);
        }
        if(appearance.collection()==3){
            slider("Effect opacity",100,appearance.natureOpacity(),appearance::natureOpacity);
            addView(label("Character outline",18));
            tile("Import all Hashira artwork (ZIP)",()->((MainActivity)getContext()).pickArtworkPack());
            addView(label("Installs missing character pairs; existing artwork is preserved.",12));
            tile("Import transparent outline PNG · "+Nichirin.SHORT[appearance.demon()],()->((MainActivity)getContext()).pickOutline());
            tile("Remove current outline",()->{HashiraOutline.file(getContext(),appearance.demon()).delete();refresh.run();rebuild();});
            slider("Outline opacity",100,appearance.outlineOpacity(),appearance::outlineOpacity);
            slider("Outline glow",100,appearance.outlineGlow(),appearance::outlineGlow);
            slider("Eye illumination",100,appearance.eyeOpacity(),appearance::eyeOpacity);
            tile("Import eye overlay",()->((MainActivity)getContext()).pickEyes());
            tile("Remove eye overlay",()->{
                HashiraOutline.eyeFile(getContext(),appearance.demon()).delete();
                refresh.run();
                rebuild();
            });

            tile("Position · "+new String[]{"Left","Centre","Right"}[appearance.outlinePosition()],()->GlassMotion.dialog(getContext(),appearance).setTitle("Outline position").setSingleChoiceItems(new String[]{"Left","Centre","Right"},appearance.outlinePosition(),(d,i)->{appearance.outlinePosition(i);d.dismiss();refresh.run();rebuild();}).show());
            Switch breathe=new Switch(getContext());breathe.setText("Breathing glow");breathe.setTextColor(Color.WHITE);breathe.setChecked(appearance.outlineBreathing());breathe.setOnCheckedChangeListener((v,on)->{appearance.outlineBreathing(on);refresh.run();});addView(breathe);
            Switch b=new Switch(getContext());b.setText("Themed startup");b.setTextColor(Color.WHITE);b.setChecked(appearance.natureStartup());b.setOnCheckedChangeListener((v,on)->{appearance.natureStartup(on);refresh.run();});addView(b);
        }
    }
    private void nexusPage(){
    addView(new NexusSettings(getContext(),appearance));
}

private void identityPage(){
        IdentityView identity=new IdentityView(getContext(),appearance);addView(identity);
        tile("Save personality",()->{identity.save();android.widget.Toast.makeText(getContext(),"Personality updated",android.widget.Toast.LENGTH_SHORT).show();rebuild();});
    }
    private void intelligencePage(){
        addView(label("Intelligence",18));
        addView(label(
            EngineRouter.name(getContext()) + " · Local AI",13
        ));
        addView(label(
            "Standalone processing · Offline",13
        ));

        Button model = new Button(getContext());
        model.setText("Choose Zeena edition");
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
        tile("Automatic model installation",()->((MainActivity)getContext()).setupModels());
        tile("Import offline speech model",()->((MainActivity)getContext()).pickSpeechModel());
    }
    private void performancePage(){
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
            ((MainActivity)getContext()).performanceStatus()+"\n\n"+Velocity.diagnostics(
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
                ((MainActivity)getContext()).performanceStatus()+"\n\n"+Velocity.diagnostics(
                    getContext(),appearance)));

        addView(check);

    }
    private void motionPage(){
        addView(label("Motion",18));
        String[] speeds={"Instant","Fast","Natural","Relaxed"};
        tile("Response writing speed · "+speeds[appearance.writingSpeed()],()->
            GlassMotion.dialog(getContext(),appearance).setTitle("Response writing speed")
            .setSingleChoiceItems(speeds,appearance.writingSpeed(),(dialog,i)->{
                appearance.writingSpeed(i);dialog.dismiss();rebuild();
            }).show());
        addView(label("Controls presentation speed, not model reasoning.",12));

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

    }
    private void aboutPage(){
        addView(label("About Zeena",25));
        String version="0.9.2";try{version=getContext().getPackageManager().getPackageInfo(getContext().getPackageName(),0).versionName;}catch(Exception ignored){}
        addView(label("Zeena Mobile V"+version+" · MFdoomed",18));addView(label("Local intelligence · Android",14));
        addView(label("Guardian · Local model integrity checks · Offline",14));
        tile("Copy Guardian diagnostic report",()->((MainActivity)getContext()).copyGuardianReport());
        if(appearance.safeMode())tile("Restore normal graphics",()->((MainActivity)getContext()).restoreGraphics());
        String[] names={"V1.1.2 — Identity","V1.1.1 — Velocity Ultra","V1.1 — Duality","V1.0.1 — Sentinel","V1.0 — Horizon","V0.9.9.2 — Guardian","V0.9.9.1 — Perfection","V0.9.8.2 — Resonance II","V0.9.8.1 — Resonance","V0.9.8 — Listen","V0.9.7.2 — Flow","V0.9.7.1 — Clarity","V0.9.7 — Serenity","V0.9.6 — Adaptive","V0.9.5 — Lightweight","V0.9.2 — Nichirin Refinement","V0.9.1 — Organise & Nichirin","V0.9 — Eden","V0.8.4 — Fluidity","V0.8.3 — Living Glass","V0.8.2","V0.8.1 — Velocity"};
        String[] changes={"Personalities and secret profile.","Native token cache and graphics.","Standard and Lite editions.","Encrypted memory and Guardian security.","Automatic model setup, device checks, verified downloads and theme-aware branding.","Recovery journal, verified speech models, import safeguards and consistent focus FPS.","Frame pacing, unified controls, portrait caching and smoother writing/voice presentation.","Incremental speech transcription and cinematic startup.","Inline microphone interface and spelling context.","Offline Whisper speech input.","Adaptive startup scheduling and transition.","Character reveal and Markdown preview improvements.","Buffered writing, softer glass and lifecycle refinement.","Automatic model routing and startup optimisation.","Reduced inference rendering overhead.","Explicit character selection and atomic theme/accent updates.","Categorised settings, edition labels and breathing effects.","Nature collection, fixed palettes and themed startup.","Softer edge lighting and progressive message reveal.","Glass motion and message transitions.","Visual and navigation refinements.","Adaptive rendering and thermal limits."};
        for(int i=0;i<names.length;i++){TextView detail=label(changes[i],14);detail.setVisibility(GONE);tile(names[i],()->detail.setVisibility(detail.getVisibility()==GONE?VISIBLE:GONE));addView(detail);}
    }
}
