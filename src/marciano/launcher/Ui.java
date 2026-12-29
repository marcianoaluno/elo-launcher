package marciano.launcher;
import android.app.Activity;
import android.graphics.Color;
import android.view.View;
import android.widget.*;
public final class Ui {
    private Ui(){}
    public static boolean dark(Activity a){return Apps.prefs(a).getBoolean("tema_escuro",true);}
    public static int bg(Activity a){return dark(a)?Color.BLACK:Color.WHITE;}
    public static int fg(Activity a){return dark(a)?Color.WHITE:Color.BLACK;}
    public static LinearLayout root(Activity a){
        LinearLayout r=new LinearLayout(a); r.setOrientation(LinearLayout.VERTICAL);
        r.setBackgroundColor(bg(a)); int p=dp(a,16); r.setPadding(p,p,p,p); return r;
    }
    public static int dp(Activity a,int v){return (int)(v*a.getResources().getDisplayMetrics().density);}
    public static TextView title(Activity a,String text,float size){
        TextView t=new TextView(a); t.setText(text); t.setTextSize(size); t.setTextColor(fg(a));
        t.setPadding(0,dp(a,8),0,dp(a,8)); return t;
    }
    public static Button button(Activity a,String text,View.OnClickListener l){
        Button b=new Button(a); b.setText(text); b.setTextSize(22f); b.setAllCaps(false);
        b.setMinHeight(dp(a,64)); b.setStateListAnimator(null); b.setElevation(0f); b.setContentDescription(text); b.setOnClickListener(l);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(0,dp(a,6),0,dp(a,6)); b.setLayoutParams(lp); return b;
    }
    public static ArrayAdapter<String> adapter(Activity a,java.util.List<String> labels){
        return adapter(a,labels,null);
    }
    public static ArrayAdapter<String> adapter(final Activity a,java.util.List<String> labels,final java.util.List<String> descriptions){
        return new ArrayAdapter<String>(a,android.R.layout.simple_list_item_1,labels){
            public View getView(int pos,View cv,android.view.ViewGroup parent){
                View v=super.getView(pos,cv,parent);
                TextView t=(TextView)v.findViewById(android.R.id.text1);
                t.setTextColor(fg(a)); t.setTextSize(24f);
                if(descriptions!=null&&pos<descriptions.size()) v.setContentDescription(descriptions.get(pos));
                int p=dp(a,20); t.setPadding(p,p,p,p); t.setMinHeight(dp(a,72));
                return v;
            }
        };
    }
}
