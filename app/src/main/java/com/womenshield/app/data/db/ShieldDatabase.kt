package com.womenshield.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.womenshield.app.data.model.EvidenceRecord
import com.womenshield.app.data.model.IncidentReport
import com.womenshield.app.data.model.SafetyPin
import com.womenshield.app.data.model.SosSessionLog
import com.womenshield.app.data.model.TrustedContact
import com.womenshield.app.data.model.UserAccount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        TrustedContact::class,
        EvidenceRecord::class,
        SafetyPin::class,
        SosSessionLog::class,
        UserAccount::class,
        IncidentReport::class
    ],
    version = 2,
    exportSchema = false
)
abstract class ShieldDatabase : RoomDatabase() {
    abstract fun contactDao(): TrustedContactDao
    abstract fun evidenceDao(): EvidenceDao
    abstract fun safetyPinDao(): SafetyPinDao
    abstract fun sosSessionDao(): SosSessionDao
    abstract fun userDao(): UserDao
    abstract fun incidentReportDao(): IncidentReportDao

    companion object {
        @Volatile
        private var INSTANCE: ShieldDatabase? = null

        fun getInstance(context: Context): ShieldDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    ShieldDatabase::class.java,
                    "womenshield_local.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                seedDefaultsIfEmpty(instance)
                instance
            }
        }

        private fun seedDefaultsIfEmpty(db: ShieldDatabase) {
            CoroutineScope(Dispatchers.IO).launch {
                if (db.safetyPinDao().count() == 0) {
                    db.safetyPinDao().insertAll(
                        listOf(
                            SafetyPin(
                                title = "Dhanmondi Police Box",
                                description = "24/7 duty officer and rapid patrol point near Satmasjid Road.",
                                category = "POLICE",
                                latitude = 23.7465,
                                longitude = 90.3760,
                                phone = "02-9111234",
                                reportsCount = 19
                            ),
                            SafetyPin(
                                title = "Mohammadpur Thana",
                                description = "Main police station with women help desk.",
                                category = "POLICE",
                                latitude = 23.7654,
                                longitude = 90.3586,
                                phone = "01320-040404",
                                reportsCount = 16
                            ),
                            SafetyPin(
                                title = "City General Hospital Emergency",
                                description = "24-hour emergency desk, ambulance access, and well-lit entrance.",
                                category = "HOSPITAL",
                                latitude = 23.7511,
                                longitude = 90.3812,
                                phone = "10616",
                                reportsCount = 14
                            ),
                            SafetyPin(
                                title = "Dhaka Medical College Emergency",
                                description = "Major 24/7 government hospital and One-Stop Crisis Center (OCC).",
                                category = "HOSPITAL",
                                latitude = 23.7259,
                                longitude = 90.3976,
                                phone = "02-55165088",
                                reportsCount = 31
                            ),
                            SafetyPin(
                                title = "Green Road 24/7 Pharmacy",
                                description = "Verified safe haven with CCTV and open overnight counter.",
                                category = "PHARMACY",
                                latitude = 23.7438,
                                longitude = 90.3854,
                                phone = "01700-112233",
                                reportsCount = 9
                            ),
                            SafetyPin(
                                title = "Poorly Lit Shortcut Lane",
                                description = "Reported low street lighting after 9 PM. Prefer main avenue.",
                                category = "UNSAFE",
                                latitude = 23.7493,
                                longitude = 90.3712,
                                reportsCount = 7
                            ),
                            SafetyPin(
                                title = "Campus Main Gate Safe Zone",
                                description = "Guards on duty 24/7 with bright lighting and active CCTV.",
                                category = "SAFE",
                                latitude = 23.7385,
                                longitude = 90.3910,
                                reportsCount = 22
                            )
                        )
                    )
                }

                if (db.contactDao().count() == 0) {
                    db.contactDao().insert(
                        TrustedContact(
                            name = "Amma (Demo Guardian)",
                            phone = "01700000001",
                            relationship = "Mother",
                            isPrimary = true,
                            smsEnabled = true,
                            callEnabled = true
                        )
                    )
                    db.contactDao().insert(
                        TrustedContact(
                            name = "Best Friend (Demo)",
                            phone = "01800000002",
                            relationship = "Friend",
                            isPrimary = false,
                            smsEnabled = true,
                            callEnabled = false
                        )
                    )
                }
            }
        }
    }
}
