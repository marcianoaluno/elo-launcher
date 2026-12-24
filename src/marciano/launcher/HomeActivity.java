package marciano.launcher;
import android.app.Activity;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
public class HomeActivity extends Activity {
    protected void onCreate(Bundle s){super.onCreate(s);build();}
    protected void onResume(){super.onResume();build();}
    public void onBackPressed(){}
    private void build(){
        LinearLayout root=Ui.root(this);
        TextView clock=Ui.title(this,new SimpleDateFormat("HH:mm",new Locale("pt","BR")).format(new Date()),44f);
        clock.setContentDescription("Hora atual "+clock.getText()); root.addView(clock);
        String date=new SimpleDateFormat("EEEE, d 'de' MMMM",new Locale("pt","BR")).format(new Date());
        root.addView(Ui.title(this,date,22f));
        root.addView(Ui.button(this,"Todos os aplicativos",v->startActivity(new Intent(this,DrawerActivity.class))));
        root.addView(Ui.button(this,"Telefone",v->safe(new Intent(Intent.ACTION_DIAL))));
        root.addView(Ui.button(this,"Configurações do celular",v->safe(new Intent(Settings.ACTION_SETTINGS))));
        root.addView(Ui.button(this,"Configurações do Elo Launcher",v->startActivity(new Intent(this,SettingsActivity.class))));
        Apps.pruneFavorites(this);
        Set<String> fav=Apps.favorites(this);
        if(!fav.isEmpty()){
            root.addView(Ui.title(this,"Favoritos",24f));
            // Favoritos como botoes, de A a Z, sem lista virtualizada.
            for(final ResolveInfo r:Apps.all(this)) if(fav.contains(r.activityInfo.packageName)){
                final String name=Apps.label(this,r);
                Button b=Ui.button(this,name,v->{
                    try{Apps.open(this,r);}catch(Exception e){toast("Não foi possível abrir "+name+".");}
                });
                b.setOnLongClickListener(v->{Apps.showOptions(this,r,this::build);return true;});
                root.addView(b);
            }
        } else {
            root.addView(Ui.title(this,"Para fixar um favorito, abra Todos os aplicativos e toque e segure no aplicativo.",20f));
        }
        ScrollView sv=new ScrollView(this); sv.addView(root); setContentView(sv);
    }
    private void safe(Intent i){try{startActivity(i);}catch(Exception e){toast("Não foi possível abrir.");}}
    private void toast(String m){Toast.makeText(this,m,Toast.LENGTH_LONG).show();}
}
