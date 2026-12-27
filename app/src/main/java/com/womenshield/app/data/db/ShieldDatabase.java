package com.womenshield.app.data.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.womenshield.app.data.model.EvidenceRecord;
import com.womenshield.app.data.model.IncidentReport;
import com.womenshield.app.data.model.SafetyPin;
import com.womenshield.app.data.model.SosSessionLog;
import com.womenshield.app.data.model.TrustedContact;
import com.womenshield.app.data.model.UserAccount;

import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
        entities = {
                TrustedContact.class,
                EvidenceRecord.class,
                SafetyPin.class,
                SosSessionLog.class,
                UserAccount.class,
                IncidentReport.class
        },
        version = 2,
        exportSchema = false
)
public abstract class ShieldDatabase extends RoomDatabase {
    public abstract TrustedContactDao contactDao();
    public abstract EvidenceDao evidenceDao();
    public abstract SafetyPinDao safetyPinDao();
    public abstract SosSessionDao sosSessionDao();
    public abstract UserDao userDao();
    public abstract IncidentReportDao incidentReportDao();

    public static final ExecutorService DB_EXECUTOR = Executors.newFixedThreadPool(4);
    private static volatile ShieldDatabase INSTANCE;

    public static ShieldDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (ShieldDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    ShieldDatabase.class,
                                    "womenshield_local.db"
                            )
                            .fallbackToDestructiveMigration()
                            .build();
                    seedDefaultsIfEmpty(INSTANCE);
                }
            }
        }
        return INSTANCE;
    }

    private static void seedDefaultsIfEmpty(ShieldDatabase db) {
        DB_EXECUTOR.execute(() -> {
            long now = System.currentTimeMillis();
            if (db.safetyPinDao().count() == 0) {
                db.safetyPinDao().insertAll(Arrays.asList(
                        new SafetyPin("Dhanmondi Police Box",
                                "24/7 duty officer and rapid patrol point near Satmasjid Road.",
                                "POLICE", 23.7465, 90.3760, "02-9111234", 19, now),
                        new SafetyPin("Mohammadpur Thana",
                                "Main police station with women help desk.",
                                "POLICE", 23.7654, 90.3586, "01320-040404", 16, now),
                        new SafetyPin("City General Hospital Emergency",
                                "24-hour emergency desk, ambulance access, and well-lit entrance.",
                                "HOSPITAL", 23.7511, 90.3812, "10616", 14, now),
                        new SafetyPin("Dhaka Medical College Emergency",
                                "Major 24/7 government hospital and One-Stop Crisis Center (OCC).",
                                "HOSPITAL", 23.7259, 90.3976, "02-55165088", 31, now),
                        new SafetyPin("Green Road 24/7 Pharmacy",
                                "Verified safe haven with CCTV and open overnight counter.",
                                "PHARMACY", 23.7438, 90.3854, "01700-112233", 9, now),
                        new SafetyPin("Poorly Lit Shortcut Lane",
                                "Reported low street lighting after 9 PM. Prefer main avenue.",
                                "UNSAFE", 23.7493, 90.3712, "999", 7, now),
                        new SafetyPin("Campus Main Gate Safe Zone",
                                "Guards on duty 24/7 with bright lighting and active CCTV.",
                                "SAFE", 23.7385, 90.3910, "999", 22, now)
                ));
            }
            if (db.contactDao().count() == 0) {
                db.contactDao().insert(new TrustedContact(
                        "Amma (Demo Guardian)", "01700000001", "Mother", true, true, true));
                db.contactDao().insert(new TrustedContact(
                        "Best Friend (Demo)", "01800000002", "Friend", false, true, false));
            }
        });
    }
}
