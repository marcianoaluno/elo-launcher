package marciano.launcher;
import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.*;
public class HomeActivity extends Activity {
    private TextView clock;
    private TextView date;
    private LinearLayout favBox;
    private Set<String> shownFavs=null;
    private boolean shownDark;
    private final SimpleDateFormat hourFmt=new SimpleDateFormat("HH:mm",new Locale("pt","BR"));
    private final SimpleDateFormat dateFmt=new SimpleDateFormat("EEEE, d 'de' MMMM",new Locale("pt","BR"));

    protected void onCreate(Bundle s){super.onCreate(s);build();}
    protected void onResume(){
        super.onResume();
        // Antes a tela inteira era reconstruída a cada retorno e a lista
        // de aplicativos recarregada na tela, deixando o leitor lento.
        // Agora só relógio/data atualizam e os favoritos, se mudaram.
        if(clock==null){ build(); return; }
        if(Ui.dark(this)!=shownDark){ build(); return; }
        updateClock();
        refreshFavorites(false);
    }
    public void onBackPressed(){}
    private void updateClock(){
        Date now=new Date();
        clock.setText(hourFmt.format(now));
        clock.setContentDescription("Hora atual "+clock.getText());
        date.setText(dateFmt.format(now));
    }
    private void build(){
        shownDark=Ui.dark(this);
        shownFavs=null;
        LinearLayout root=Ui.root(this);
        clock=Ui.title(this,"",44f);
        root.addView(clock);
        date=Ui.title(this,"",22f);
        root.addView(date);
        updateClock();
        root.addView(Ui.button(this,"Todos os aplicativos",v->startActivity(new Intent(this,DrawerActivity.class))));
        root.addView(Ui.button(this,"Telefone",v->safe(new Intent(Intent.ACTION_DIAL))));
        root.addView(Ui.button(this,"Configurações do celular",v->safe(new Intent(Settings.ACTION_SETTINGS))));
        root.addView(Ui.button(this,"Configurações do Elo Launcher",v->startActivity(new Intent(this,SettingsActivity.class))));
        favBox=new LinearLayout(this);
        favBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(favBox);
        ScrollView sv=new ScrollView(this); sv.addView(root); setContentView(sv);
        refreshFavorites(true);
    }
    private void refreshFavorites(boolean force){
        final Set<String> fav=Apps.favorites(this);
        if(!force&&fav.equals(shownFavs)&&Apps.cached()!=null) return;
        // Favoritos vêm da lista em cache; se ainda não carregou, carrega
        // em segundo plano sem travar a tela inicial.
        Apps.loadAsync(this,apps->{
            if(favBox==null) return;
            Apps.pruneFavorites(this,apps);
            Set<String> current=Apps.favorites(this);
            if(current.equals(shownFavs)) return;
            shownFavs=new HashSet<>(current);
            favBox.removeAllViews();
            if(!current.isEmpty()){
                favBox.addView(Ui.title(this,"Favoritos",24f));
                for(final Apps.Entry e:apps) if(current.contains(e.pkg)){
                    Button b=Ui.button(this,e.name,v->{
                        try{Apps.open(this,e.info);}catch(Exception ex){toast("Não foi possível abrir "+e.name+".");}
                    });
                    b.setOnLongClickListener(v->{Apps.showOptions(this,e.info,()->refreshFavorites(true));return true;});
                    favBox.addView(b);
                }
            } else {
                favBox.addView(Ui.title(this,"Para fixar um favorito, abra Todos os aplicativos e toque e segure no aplicativo.",20f));
            }
        });
    }
    private void safe(Intent i){try{startActivity(i);}catch(Exception e){toast("Não foi possível abrir.");}}
    private void toast(String m){Toast.makeText(this,m,Toast.LENGTH_LONG).show();}
}
