package marciano.launcher;

import android.app.Activity;
import android.app.role.RoleManager;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

/**
 * Pede ao sistema para tornar o Elo Launcher a tela inicial padrao.
 * Necessario porque alguns aparelhos (ex.: Xiaomi/HyperOS) escondem
 * launchers de terceiros da lista de aplicativos padrao; o pedido
 * direto do papel HOME faz o sistema mostrar a confirmacao.
 */
public class SetHomeActivity extends Activity {
    private static final int REQ_HOME_ROLE = 1;
    private boolean triedSettings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager rm = (RoleManager) getSystemService(ROLE_SERVICE);
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME)) {
                if (rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                    Toast.makeText(this,
                            "O Elo Launcher já é a tela inicial padrão.",
                            Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                try {
                    startActivityForResult(
                            rm.createRequestRoleIntent(RoleManager.ROLE_HOME),
                            REQ_HOME_ROLE);
                    return;
                } catch (Exception ignored) {
                    // Cai para a tela de configuracao abaixo.
                }
            }
        }
        openHomeSettings();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_HOME_ROLE) {
            finish();
            return;
        }
        boolean held = false;
        if (Build.VERSION.SDK_INT >= 29) {
            RoleManager rm = (RoleManager) getSystemService(ROLE_SERVICE);
            held = rm != null && rm.isRoleHeld(RoleManager.ROLE_HOME);
        }
        if (held) {
            Toast.makeText(this,
                    "Pronto! O Elo Launcher agora é a tela inicial padrão.",
                    Toast.LENGTH_LONG).show();
            finish();
        } else {
            Toast.makeText(this,
                    "Se o Elo Launcher não aparecer na lista, redefina o "
                            + "padrão e aperte o botão Início para escolher.",
                    Toast.LENGTH_LONG).show();
            openHomeSettings();
        }
    }

    private void openHomeSettings() {
        if (triedSettings) {
            finish();
            return;
        }
        triedSettings = true;
        try {
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {
            }
        }
        finish();
    }
}
