package mx.edu.labs.correocliente;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.Toast;

public class MainActivity extends Activity {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long readyAt;
    private boolean showingForm;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        readyAt = state == null ? SystemClock.elapsedRealtime() + 4000 : state.getLong("readyAt");
        if (readyAt <= SystemClock.elapsedRealtime()) {
            showForm();
        } else {
            setContentView(R.layout.activity_splash);
            handler.postDelayed(this::showForm, readyAt - SystemClock.elapsedRealtime());
        }
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putLong("readyAt", showingForm ? 0 : readyAt);
    }
    @Override protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
    private EditText field(int id) { return findViewById(id); }
    private String value(int id) { return field(id).getText().toString().trim(); }
    private void showForm() {
        showingForm = true;
        setContentView(R.layout.activity_main);
        field(R.id.edtDe).setEnabled(false);
        field(R.id.edtDe).setHint("Cuenta del cliente de correo");
        findViewById(R.id.btnAceptar).setOnClickListener(v -> compose());
        findViewById(R.id.btnCancelar).setOnClickListener(v -> new AlertDialog.Builder(this)
                .setMessage("¿Descartar este borrador?")
                .setNegativeButton("Volver", null)
                .setPositiveButton("Descartar", (dialog, which) -> {
                    for (int id : new int[]{R.id.edtPara, R.id.edtCC, R.id.edtCCo, R.id.edtAsunto, R.id.edtMensaje})
                        field(id).setText("");
                }).show());
    }
    private void compose() {
        String to = value(R.id.edtPara), subject = value(R.id.edtAsunto);
        if (!Patterns.EMAIL_ADDRESS.matcher(to).matches()) {
            field(R.id.edtPara).setError("Ingresa un destinatario válido");
            field(R.id.edtPara).requestFocus();
            return;
        }
        if (subject.isEmpty()) {
            field(R.id.edtAsunto).setError("Escribe el asunto");
            field(R.id.edtAsunto).requestFocus();
            return;
        }
        StringBuilder uri = new StringBuilder("mailto:").append(Uri.encode(to, "@"))
                .append("?subject=").append(Uri.encode(subject))
                .append("&body=").append(Uri.encode(field(R.id.edtMensaje).getText().toString()));
        if (!addCopy(uri, "cc", R.id.edtCC) || !addCopy(uri, "bcc", R.id.edtCCo)) return;
        try {
            startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse(uri.toString())));
        } catch (ActivityNotFoundException ex) {
            Toast.makeText(this, "Configura una aplicación de correo", Toast.LENGTH_LONG).show();
        }
    }
    private boolean addCopy(StringBuilder uri, String key, int id) {
        String address = value(id);
        if (address.isEmpty()) return true;
        if (!Patterns.EMAIL_ADDRESS.matcher(address).matches()) {
            field(id).setError("Ingresa una dirección válida");
            return false;
        }
        uri.append('&').append(key).append('=').append(Uri.encode(address));
        return true;
    }
}
