package app.bookflow.reader;

import android.content.Intent;
import android.os.Bundle;
import app.bookflow.reader.tts.BookFlowTtsPlugin;
import app.bookflow.reader.tts.BookFlowTtsSessionState;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
  @Override
  public void onCreate(Bundle savedInstanceState) {
    registerPlugin(BookFlowTtsPlugin.class);
    super.onCreate(savedInstanceState);
    handleLaunchIntent(getIntent());
  }

  @Override
  protected void onNewIntent(Intent intent) {
    super.onNewIntent(intent);
    setIntent(intent);
    handleLaunchIntent(intent);
  }

  private void handleLaunchIntent(Intent intent) {
    if (intent == null) return;
    BookFlowTtsSessionState state = BookFlowTtsSessionState.getInstance(this);
    String openBookId = intent.getStringExtra("openBookId");
    if (openBookId != null && !openBookId.trim().isEmpty()) {
      state.setPendingLaunchBookId(this, openBookId);
    }
    if (intent.getBooleanExtra("openTtsSettings", false)) {
      state.setPendingOpenTtsSettings(this, true);
    }
  }
}
