package marciano.launcher;
import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
public class SettingsActivity extends Activity {
    protected void onCreate(Bundle s){super.onCreate(s);build();}
    private void build(){
        LinearLayout root=Ui.root(this);
        root.addView(Ui.title(this,"Configurações do Elo Launcher",28f));
        root.addView(Ui.button(this,"Definir como tela inicial padrão",v->startActivity(new Intent(this,SetHomeActivity.class))));
        boolean dark=Ui.dark(this);
        root.addView(Ui.button(this,dark?"Tema escuro ligado. Toque para tema claro":"Tema claro ligado. Toque para tema escuro",v->{
            Apps.prefs(this).edit().putBoolean("tema_escuro",!dark).apply(); build();
        }));
        root.addView(Ui.button(this,"Papel de parede",v->{
            try{startActivity(Intent.createChooser(new Intent(Intent.ACTION_SET_WALLPAPER),"Papel de parede"));}
            catch(Exception e){Toast.makeText(this,"Não foi possível abrir o papel de parede.",Toast.LENGTH_LONG).show();}
        }));
        root.addView(Ui.title(this,"Ajuda",24f));
        root.addView(Ui.title(this,"Todos os aplicativos mostra tudo que está instalado, de A a Z, direto, um embaixo do outro.",20f));
        root.addView(Ui.title(this,"Para remover um aplicativo dos favoritos, ver as informações dele, limpar dados ou desinstalar, toque e segure no aplicativo, na tela inicial ou em Todos os aplicativos, e escolha a opção.",20f));
        root.addView(Ui.title(this,"Sobre",24f));
        root.addView(Ui.title(this,"Elo Launcher, versão 2.4. Por Marciano dos Santos. Tela inicial simples e acessível, feita para leitor de tela, com botões e letras grandes.",20f));
        ScrollView sv=new ScrollView(this); sv.addView(root); setContentView(sv);
    }
}
