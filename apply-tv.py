from pathlib import Path
import shutil
root = Path("upstream")
shutil.copytree("overlay", root, dirs_exist_ok=True)
p = root / "app/src/main/java/org/schabi/newpipe/MainActivity.java"
s = p.read_text()
anchor = "public class MainActivity extends AppCompatActivity {"
assert s.count(anchor) == 1
s = s.replace(anchor, anchor + """
    private final TvMouse tvMouse = new TvMouse(this);

    @Override
    public boolean dispatchKeyEvent(final android.view.KeyEvent event) {
        return tvMouse.handle(event) || super.dispatchKeyEvent(event);
    }

    @Override
    protected void onPause() {
        tvMouse.hide();
        super.onPause();
    }
""")
p.write_text(s)
p = root / "app/build.gradle.kts"
s = p.read_text()
start = s.index("            // suffix the app id and the app name with git branch name")
end = s.index("\n        }", start)
s = s[:start] + '            applicationIdSuffix = ".firetv"\n            resValue("string", "app_name", "NewPipe Fire TV")' + s[end:]
p.write_text(s)
