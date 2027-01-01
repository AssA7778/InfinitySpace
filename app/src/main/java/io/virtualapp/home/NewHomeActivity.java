package io.virtualapp.home;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.appcompat.widget.PopupMenu;
import androidx.recyclerview.widget.RecyclerView;
import androidx.appcompat.widget.Toolbar;
import android.text.TextUtils;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import com.lody.virtual.client.core.VirtualCore;

import io.virtualapp.R;
import io.virtualapp.VCommends;
import io.virtualapp.home.adapters.HomeAppAdapter;
import io.virtualapp.home.models.AppData;
import io.virtualapp.home.models.PackageAppData;
import io.virtualapp.home.repo.AppRepository;
import io.virtualapp.settings.SettingsActivity;

public class NewHomeActivity extends AppCompatActivity {

    private static final String TAG = NewHomeActivity.class.getSimpleName();
    private Handler mUiHandler;

    private RecyclerView mRecyclerView;
    private ProgressBar mProgressBar;
    private View mEmptyView;
    private FloatingActionButton mFab;
    private HomeAppAdapter mAdapter;
    private AppRepository mRepository;

    public static void goHome(Context context) {
        Intent intent = new Intent(context, NewHomeActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);
        mUiHandler = new Handler(getMainLooper());

        // Toolbar — dark gray with white text
        Toolbar toolbar = findViewById(R.id.home_toolbar);
        setSupportActionBar(toolbar);

        // Views
        mRecyclerView = findViewById(R.id.home_recycler_view);
        mProgressBar = findViewById(R.id.home_progress_bar);
        mEmptyView = findViewById(R.id.home_empty_view);
        mFab = findViewById(R.id.home_fab_add);

        GridLayoutManager layoutManager = new GridLayoutManager(this, 4);
        layoutManager.setItemPrefetchEnabled(true);
        layoutManager.setInitialPrefetchItemCount(8);
        mRecyclerView.setLayoutManager(layoutManager);
        mRecyclerView.setItemViewCacheSize(20);
        mRecyclerView.setHasFixedSize(true);

        mAdapter = new HomeAppAdapter(this);
        mRecyclerView.setAdapter(mAdapter);
        mAdapter.setOnAppClickListener(new HomeAppAdapter.OnAppClickListener() {
            @Override
            public void onAppClick(AppData data, int position) {
                if (data instanceof PackageAppData) {
                    PackageAppData appData = (PackageAppData) data;
                    if (!appData.isLoading) {
                        appData.isLoading = true;
                        mAdapter.notifyItemChanged(position);
                        try {
                            LoadingActivity.launch(NewHomeActivity.this, appData.packageName, appData.userId);
                        } catch (Throwable e) {
                            e.printStackTrace();
                        }
                        mUiHandler.postDelayed(() -> {
                            appData.isLoading = false;
                            int current = mAdapter.getData().indexOf(appData);
                            if (current >= 0) mAdapter.notifyItemChanged(current);
                        }, 3000);
                    }
                }
            }

            @Override
            public void onAppLongClick(AppData data, int position) {
                if (data instanceof PackageAppData) {
                    showAppPopupMenu((PackageAppData) data, position);
                }
            }
        });

        // FAB
        mFab.setOnClickListener(v -> ListAppActivity.gotoListApp(this));

        // FAB show/hide on scroll
        mRecyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                if (dy > 10) {
                    mFab.hide();
                } else if (dy < -10) {
                    mFab.show();
                }
            }
        });

        mRepository = new AppRepository(this);
    }


    private void showAppPopupMenu(PackageAppData appData, int position) {
        View itemView = mRecyclerView.findViewHolderForAdapterPosition(position) != null
                ? mRecyclerView.findViewHolderForAdapterPosition(position).itemView
                : mRecyclerView;
        PopupMenu popup = new PopupMenu(this, itemView);
        popup.getMenuInflater().inflate(R.menu.app_popup_menu, popup.getMenu());
        popup.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.app_clear) {
                confirmClearData(appData);
            } else if (id == R.id.app_stop) {
                confirmStopApp(appData);
            } else if (id == R.id.app_remove) {
                confirmUninstall(appData);
            }
            return true;
        });
        popup.show();
    }

    private void confirmClearData(PackageAppData appData) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.home_menu_clear_title)
                .setMessage(String.format(getString(R.string.home_menu_clear_content), appData.name))
                .setPositiveButton(android.R.string.yes, (d, w) -> {
                    try {
                        boolean cleared = VirtualCore.get().clearPackageAsUser(appData.userId, appData.packageName);
                        Toast.makeText(this, cleared ? R.string.clone_cleared : R.string.clone_action_failed,
                                Toast.LENGTH_SHORT).show();
                    } catch (Throwable e) {
                        Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.no, null)
                .show();
    }

    private void confirmStopApp(PackageAppData appData) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.home_menu_kill_title)
                .setMessage(String.format(getString(R.string.home_menu_kill_content), appData.name))
                .setPositiveButton(android.R.string.yes, (d, w) -> {
                    try {
                        VirtualCore.get().killApp(appData.packageName, appData.userId);
                        Toast.makeText(this, R.string.clone_stopped, Toast.LENGTH_SHORT).show();
                    } catch (Throwable e) {
                        Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.no, null)
                .show();
    }

    private void confirmUninstall(PackageAppData appData) {
        new AlertDialog.Builder(this)
                .setTitle(R.string.home_menu_delete_title)
                .setMessage(String.format(getString(R.string.home_menu_delete_content), appData.name))
                .setPositiveButton(android.R.string.yes, (d, w) -> {
                    try {
                        if (!VirtualCore.get().uninstallPackageAsUser(appData.packageName, appData.userId)) {
                            Toast.makeText(this, R.string.clone_action_failed, Toast.LENGTH_SHORT).show();
                        }
                        loadApps();
                    } catch (Throwable e) {
                        Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.no, null)
                .show();
    }

    private void loadApps() {
        mProgressBar.setVisibility(View.VISIBLE);
        mEmptyView.setVisibility(View.GONE);
        mRepository.getVirtualApps().done(apps -> runOnUiThread(() -> {
            mProgressBar.setVisibility(View.GONE);
            mAdapter.setData(apps);
            updateEmptyView();
        })).fail(err -> runOnUiThread(() -> {
            mProgressBar.setVisibility(View.GONE);
            Log.e(TAG, "Failed to load virtual apps", (Throwable) err);
            updateEmptyView();
        }));
    }

    private void updateEmptyView() {
        if (mAdapter.getItemCount() == 0) {
            mEmptyView.setVisibility(View.VISIBLE);
            mRecyclerView.setVisibility(View.GONE);
        } else {
            mEmptyView.setVisibility(View.GONE);
            mRecyclerView.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadApps();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.main_setting) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.main_reboot) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.settings_reboot_title)
                    .setMessage(R.string.settings_reboot_content)
                    .setPositiveButton(android.R.string.yes, (d, w) -> {
                        VirtualCore.get().killAllApps();
                        Toast.makeText(this, R.string.clone_stopped, Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton(android.R.string.no, null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == VCommends.REQUEST_SELECT_APP) {
            loadApps();
        }
    }

    public void startVirtualActivity(Intent intent, Bundle options, int usedId) {
        String packageName = intent.getPackage();
        if (TextUtils.isEmpty(packageName)) {
            ComponentName component = intent.getComponent();
            if (component != null) {
                packageName = component.getPackageName();
            }
        }
        if (packageName == null) {
            try {
                startActivity(intent);
                return;
            } catch (Throwable ignored) {
            }
        }
        boolean result = LoadingActivity.launch(this, packageName, usedId);
        if (!result) {
            throw new ActivityNotFoundException("can not launch activity for: " + intent);
        }
    }
}
