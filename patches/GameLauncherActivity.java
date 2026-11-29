package com.winlator;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.winlator.container.Container;
import com.winlator.container.ContainerManager;
import com.winlator.xenvironment.RootFS;
import com.winlator.xenvironment.RootFSInstaller;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import java.util.concurrent.Executors;

/** A small front end for importing a PC installation into a Winlator container. */
public class GameLauncherActivity extends AppCompatActivity {
    private static final int PICK_FOLDER = 102;
    private static final String PREFS = "game_launcher";
    private SharedPreferences preferences;
    private TextView status;
    private Button selectButton;
    private Button playButton;
    private boolean busy;

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        preferences = getSharedPreferences(PREFS, MODE_PRIVATE);
        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        int pad = (int)(24 * getResources().getDisplayMetrics().density);
        content.setPadding(pad, pad, pad, pad);
        content.setGravity(Gravity.CENTER_HORIZONTAL);
        scroll.addView(content);
        TextView title = new TextView(this);
        title.setText("South Park Launcher");
        title.setTextSize(26);
        content.addView(title);
        TextView instructions = new TextView(this);
        instructions.setText("Selecione a pasta completa da instalação de PC, que deve conter SouthPark_TFBW.exe. Os arquivos serão copiados para o armazenamento do aplicativo; é necessário espaço livre suficiente.\n\nEsta versão usa Winlator. A compatibilidade com o jogo e com seu aparelho não foi verificada.");
        instructions.setPadding(0, pad, 0, pad);
        content.addView(instructions);
        status = new TextView(this);
        content.addView(status);
        selectButton = new Button(this);
        selectButton.setText("Selecionar pasta do jogo");
        selectButton.setOnClickListener(v -> selectFolder());
        content.addView(selectButton);
        playButton = new Button(this);
        playButton.setText("Jogar");
        playButton.setOnClickListener(v -> play());
        content.addView(playButton);
        Button settings = new Button(this);
        settings.setText("Configurações do Winlator");
        settings.setOnClickListener(v -> startActivity(new Intent(this, MainActivity.class)));
        content.addView(settings);
        setContentView(scroll);
        refresh();
        RootFSInstaller.installIfNeeded(this);
    }

    @Override protected void onResume() {
        super.onResume();
        if (status != null && !busy) refresh();
    }

    private void refresh() {
        String executable = preferences.getString("executable", "");
        boolean present = !executable.isEmpty() && new File(executable).isFile();
        status.setText(present ? "Arquivos importados. Pronto para tentar iniciar." : "Nenhuma instalação importada.");
        selectButton.setEnabled(!busy);
        playButton.setEnabled(!busy && present);
    }

    private void selectFolder() {
        if (!RootFS.find(this).isValid() || RootFS.find(this).getVersion() < RootFSInstaller.LATEST_VERSION) {
            status.setText("Aguarde a instalação dos arquivos do ambiente e tente novamente.");
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivityForResult(intent, PICK_FOLDER);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_FOLDER || resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri tree = data.getData();
        busy = true;
        refresh();
        status.setText("Preparando ambiente...");
        ContainerManager manager = new ContainerManager(this);
        Container existing = manager.getContainerById(preferences.getInt("container", 0));
        if (existing != null) {
            importFolder(tree, existing);
            return;
        }
        try {
            JSONObject config = new JSONObject();
            config.put("name", "South Park");
            manager.createContainerAsync(config, container -> {
                if (container == null) {
                    fail("Não foi possível criar o ambiente.");
                    return;
                }
                preferences.edit().putInt("container", container.id).apply();
                importFolder(tree, container);
            });
        } catch (Exception e) { fail("Não foi possível preparar o ambiente."); }
    }

    private void importFolder(Uri tree, Container container) {
        status.setText("Copiando arquivos. Mantenha o aplicativo aberto; isso pode demorar.");
        File drive = new File(container.getRootDir(), ".wine/drive_c");
        File destination = new File(drive, "SouthPark-" + UUID.randomUUID());
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                if (!destination.mkdirs()) throw new IOException("Não foi possível criar a pasta de destino");
                String rootId = DocumentsContract.getTreeDocumentId(tree);
                copyDirectory(tree, rootId, destination, 0);
                File[] files = destination.listFiles();
                File exe = null;
                if (files != null) for (File file : files) {
                    if (file.isFile() && file.getName().equalsIgnoreCase("SouthPark_TFBW.exe")) exe = file;
                }
                if (exe == null) throw new IOException("SouthPark_TFBW.exe não foi encontrado na pasta selecionada");
                if (!preferences.edit().putInt("container", container.id).putString("executable", exe.getAbsolutePath()).commit()) {
                    throw new IOException("Não foi possível salvar a instalação");
                }
                runOnUiThread(() -> { busy = false; refresh(); });
            } catch (Exception e) {
                deleteTree(destination);
                runOnUiThread(() -> fail("Falha ao importar: " + (e.getMessage() != null ? e.getMessage() : "erro de leitura")));
            }
        });
    }

    private void copyDirectory(Uri tree, String documentId, File output, int depth) throws IOException {
        if (depth > 64) throw new IOException("Estrutura de pastas profunda demais");
        Uri children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, documentId);
        String[] columns = {DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE};
        try (Cursor cursor = getContentResolver().query(children, columns, null, null, null)) {
            if (cursor == null) throw new IOException("Não foi possível ler a pasta");
            while (cursor.moveToNext()) {
                String id = cursor.getString(0), name = cursor.getString(1), mime = cursor.getString(2);
                if (id == null || name == null || name.isEmpty() || name.equals(".") || name.equals("..") || name.contains("/") || name.contains("\\")) throw new IOException("Nome de arquivo inválido");
                File target = new File(output, name);
                if (target.exists()) throw new IOException("Nome de arquivo duplicado: " + name);
                if (DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)) {
                    if (!target.mkdir()) throw new IOException("Não foi possível criar " + name);
                    copyDirectory(tree, id, target, depth + 1);
                } else {
                    Uri uri = DocumentsContract.buildDocumentUriUsingTree(tree, id);
                    try (InputStream in = getContentResolver().openInputStream(uri); FileOutputStream out = new FileOutputStream(target)) {
                        if (in == null) throw new IOException("Não foi possível abrir " + name);
                        byte[] buffer = new byte[128 * 1024];
                        int read;
                        while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
                    }
                }
            }
        }
    }

    private static void deleteTree(File file) {
        File[] children = file.listFiles();
        if (children != null) for (File child : children) deleteTree(child);
        file.delete();
    }

    private void fail(String message) {
        busy = false;
        refresh();
        status.setText(message);
    }

    private void play() {
        ContainerManager manager = new ContainerManager(this);
        Container container = manager.getContainerById(preferences.getInt("container", 0));
        String executable = preferences.getString("executable", "");
        if (container == null || executable.isEmpty() || !new File(executable).isFile()) {
            status.setText("Selecione a pasta do jogo novamente.");
            return;
        }
        Intent intent = new Intent(this, XServerDisplayActivity.class);
        intent.putExtra("container_id", container.id);
        intent.putExtra("exec_path", executable);
        startActivity(intent);
    }
}
