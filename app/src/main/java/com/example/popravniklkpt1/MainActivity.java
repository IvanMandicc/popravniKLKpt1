package com.example.popravniklkpt1;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    private static final float PRAG = 4f; // proizvoljan prag za proximity
    private static final int LOCATION_REQUEST_CODE = 100;

    private CheckBox cbKontinenti, cbDrzave;
    private ImageButton btnKamera;
    private TextView tvProximity, tvDrugi;

    private SensorManager sensorManager;
    private Sensor proximitySensor;
    private boolean blizuPrikazano = false;

    private LocationManager locationManager;
    private AppDatabase db;

    private ActivityResultLauncher<Void> kameraLauncher;

    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location location) {
            tvDrugi.setText("Lokacija: " + location.getLatitude() + ", " + location.getLongitude());
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        cbKontinenti = findViewById(R.id.cbKontinenti);
        cbDrzave = findViewById(R.id.cbDrzave);
        btnKamera = findViewById(R.id.btnKamera);
        tvProximity = findViewById(R.id.tvProximity);
        tvDrugi = findViewById(R.id.tvDrugi);

        db = AppDatabase.getInstance(this);

        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        proximitySensor = sensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY);

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION},
                    LOCATION_REQUEST_CODE);
        }

        // 4 - kamera: potvrdom snimanja slika se cuva u cache direktorijum
        kameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicturePreview(),
                bitmap -> {
                    if (bitmap != null) {
                        sacuvajSliku(bitmap);
                    }
                });

        btnKamera.setOnClickListener(v -> kameraLauncher.launch(null));

        // 6 - prvi checkbox: preuzmi kontinente i sacuvaj one sa populacijom > 1000
        cbKontinenti.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                preuzmiKontinente();
            }
        });

        // 7 - drugi checkbox: broj drzava treceg kontinenta / lokacija
        cbDrzave.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                zaustaviLokaciju();
                Continent treci = db.continentDao().getThird();
                if (treci != null) {
                    tvDrugi.setText("Broj drzava treceg kontinenta (" + treci.name + "): " + treci.countries);
                } else {
                    tvDrugi.setText("Nema treceg kontinenta u bazi");
                }
            } else {
                pokreniLokaciju();
            }
        });
    }

    // 3 - proximity senzor
    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_PROXIMITY) {
            float vrednost = event.values[0];
            tvProximity.setText("Proximity: " + vrednost);

            if (vrednost < PRAG) {
                if (!blizuPrikazano) {
                    Toast.makeText(this, "blizu", Toast.LENGTH_SHORT).show();
                    blizuPrikazano = true;
                }
            } else {
                blizuPrikazano = false;
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void sacuvajSliku(Bitmap bitmap) {
        try {
            File file = new File(getCacheDir(), "slika_" + System.currentTimeMillis() + ".jpg");
            FileOutputStream fos = new FileOutputStream(file);
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, fos);
            fos.close();
            Toast.makeText(this, "Sacuvano: " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "Greska pri cuvanju slike", Toast.LENGTH_SHORT).show();
        }
    }

    private void preuzmiKontinente() {
        RetrofitClient.getApi().getContinents().enqueue(new Callback<List<Continent>>() {
            @Override
            public void onResponse(@NonNull Call<List<Continent>> call,
                                   @NonNull Response<List<Continent>> response) {
                if (response.isSuccessful() && response.body() != null) {
                    List<Continent> zaBazu = new ArrayList<>();
                    for (Continent c : response.body()) {
                        if (c.population > 1000) {
                            zaBazu.add(c);
                        }
                    }
                    db.continentDao().deleteAll();
                    db.continentDao().insertAll(zaBazu);
                    Toast.makeText(MainActivity.this,
                            "Sacuvano kontinenata: " + zaBazu.size(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Continent>> call, @NonNull Throwable t) {
                Toast.makeText(MainActivity.this,
                        "Greska: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void pokreniLokaciju() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            tvDrugi.setText("Nema dozvole za lokaciju");
            return;
        }
        Location poslednja = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        if (poslednja != null) {
            tvDrugi.setText("Lokacija: " + poslednja.getLatitude() + ", " + poslednja.getLongitude());
        } else {
            tvDrugi.setText("Cekam lokaciju...");
        }
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER,
                2000, 1, locationListener);
    }

    private void zaustaviLokaciju() {
        locationManager.removeUpdates(locationListener);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (proximitySensor != null) {
            sensorManager.registerListener(this, proximitySensor, SensorManager.SENSOR_DELAY_NORMAL);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
        zaustaviLokaciju();
    }
}