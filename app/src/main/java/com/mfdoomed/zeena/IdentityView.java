package com.mfdoomed.zeena;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.view.View;
import android.view.Gravity;
import android.widget.*;
public final class IdentityView extends LinearLayout {
 private final Appearance appearance;
 private final RadioGroup group;
 private final TextView notice;
 private final String[] ids={Personality.ASSISTANT,Personality.FRIEND,Personality.THERAPIST,Personality.FATHER};
 private String selected;
 private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
 private TextView label(String s,int size){TextView t=new TextView(getContext());t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);t.setPadding(0,dp(8),0,dp(8));return t;}
 public IdentityView(Context c,Appearance a){
  super(c);appearance=a;selected=Personality.selected(c);setOrientation(VERTICAL);
  addView(label("Make me yours.",23));addView(label("Choose how Zeena speaks with you.",14));
  group=new RadioGroup(c);group.setOrientation(VERTICAL);addView(group,new LayoutParams(-1,-2));
  for(String id:ids){RadioButton b=new RadioButton(c);b.setId(View.generateViewId());b.setText(Personality.name(id)+"\n"+Personality.description(id));b.setTextColor(Color.WHITE);b.setTextSize(15);b.setButtonTintList(ColorStateList.valueOf(a.controlAccent()));b.setPadding(dp(12),dp(12),dp(12),dp(12));RadioGroup.LayoutParams lp=new RadioGroup.LayoutParams(-1,-2);lp.bottomMargin=dp(8);group.addView(b,lp);if(id.equals(Personality.FATHER)&&!Personality.unlocked(c))b.setVisibility(GONE);if(id.equals(selected))group.check(b.getId());}
  TextView secret=label("Secret option",11);secret.setGravity(Gravity.CENTER);secret.setTextColor(a.muted());secret.setMinHeight(dp(48));secret.setFocusable(true);addView(secret);secret.setVisibility(Personality.unlocked(c)?GONE:VISIBLE);
  notice=label("General emotional support, not professional therapy.",12);addView(notice);
  group.setOnCheckedChangeListener((g,id)->{for(int i=0;i<ids.length;i++)if(g.getChildAt(i).getId()==id)selected=ids[i];Personality.select(c,selected);refresh();});
  secret.setOnClickListener(v->{Personality.unlock(c);secret.setVisibility(GONE);View father=group.getChildAt(3);father.setVisibility(VISIBLE);if(GlassMotion.canAnimate(c,a)){father.setAlpha(0f);father.animate().alpha(1f).setDuration(320).start();}group.check(father.getId());announceForAccessibility("Secret personality unlocked");});refresh();
 }
 private void refresh(){for(int i=0;i<ids.length;i++)group.getChildAt(i).setBackground(appearance.glass(dp(20),dp(1),ids[i].equals(selected)));notice.setVisibility(Personality.THERAPIST.equals(selected)?VISIBLE:GONE);}
 public void save(){Personality.select(getContext(),selected);}
}
