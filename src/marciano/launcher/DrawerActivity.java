package marciano.launcher;
import android.app.Activity;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.text.*;
import android.view.Gravity;
import android.widget.*;
import java.text.Normalizer;
import java.util.*;
public class DrawerActivity extends Activity {
    private List<ResolveInfo> all=new ArrayList<>();
    private TextView title;
    private EditText search;
    private ScrollView scroll;
    private LinearLayout items;
    private boolean firstResume=true;
    protected void onCreate(Bundle s){
        super.onCreate(s);
        LinearLayout root=Ui.root(this);
        title=Ui.title(this,"Todos os aplicativos",28f);
        root.addView(title);
        search=new EditText(this);
        search.setHint("Buscar aplicativo"); search.setTextSize(22f); search.setTextColor(Ui.fg(this));
        search.setContentDescription("Buscar aplicativo"); search.setMinHeight(Ui.dp(this,64));
        root.addView(search);
        // Todos os aplicativos de uma vez, de A a Z, um embaixo do outro.
        // Sem lista virtualizada: o leitor de tela desliza direto de um
        // aplicativo para o outro, sem anunciar "lista" a cada pagina.
        scroll=new ScrollView(this);
        items=new LinearLayout(this);
        items.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(items);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        setContentView(root);
        refresh();
        show("",false);
        search.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence c,int a,int b,int d){}
            public void onTextChanged(CharSequence c,int a,int b,int d){show(c.toString(),false);}
            public void afterTextChanged(Editable e){}
        });
    }
    protected void onResume(){
        super.onResume();
        if(firstResume){firstResume=false;return;}
        // Atualiza ao voltar, por exemplo depois de desinstalar,
        // mantendo a posicao onde ele estava na lista.
        refresh();
        if(search!=null) show(search.getText().toString(),true);
    }
    private void refresh(){
        all=Apps.allFresh(this);
        title.setContentDescription("Todos os aplicativos. "+all.size()+" aplicativos, de A a Z.");
    }
    private void show(String q,boolean keepScroll){
        final int y=keepScroll?scroll.getScrollY():0;
        items.removeAllViews();
        String f=normalize(q);
        int shown=0;
        for(final ResolveInfo r:all){
            final String name=Apps.label(this,r);
            if(!f.isEmpty()&&!normalize(name).contains(f)) continue;
            shown++;
            Button b=new Button(this);
            b.setText(name); b.setTextSize(24f); b.setAllCaps(false);
            b.setGravity(Gravity.LEFT|Gravity.CENTER_VERTICAL);
            b.setMinHeight(Ui.dp(this,72));
            int p=Ui.dp(this,20); b.setPadding(p,p,p,p);
            boolean fav=Apps.isFavorite(this,r.activityInfo.packageName);
            b.setContentDescription(name+(fav?". Favorito":""));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
            lp.setMargins(0,Ui.dp(this,4),0,Ui.dp(this,4));
            b.setLayoutParams(lp);
            b.setOnClickListener(v->{
                try{Apps.open(this,r);}catch(Exception e){toast("Não foi possível abrir "+name+".");}
            });
            b.setOnLongClickListener(v->{
                Apps.showOptions(this,r,()->show(search.getText().toString(),true));
                return true;
            });
            items.addView(b);
        }
        if(shown==0) items.addView(Ui.title(this,"Nenhum aplicativo encontrado",22f));
        scroll.post(()->scroll.scrollTo(0,y));
    }
    /** Busca sem acento: "configuracoes" acha "Configurações". */
    private static String normalize(String s){
        String n=Normalizer.normalize(s.trim(),Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}+","").toLowerCase(new Locale("pt","BR"));
    }
    private void toast(String m){Toast.makeText(this,m,Toast.LENGTH_LONG).show();}
}
