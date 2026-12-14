package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
  entities =
    [
      DistributionBatchEntity::class,
      DistributionItemEntity::class,
      PaymentRecordEntity::class,
      SavedPosEntity::class,
      FieldTaskEntity::class,
    ],
  version = 1,
  exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
  abstract fun distributionDao(): DistributionDao

  abstract fun fieldTaskDao(): FieldTaskDao

  companion object {
    @Volatile private var INSTANCE: AppDatabase? = null

    fun getInstance(context: Context): AppDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "alraheeq_distribution.db",
              )
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}

object ReferenceCatalog {
  val southernAndEasternBranches =
    listOf(
      "عدن - الإدارة العامة",
      "عدن - المنصورة",
      "عدن - كريتر",
      "عدن - الشيخ عثمان",
      "عدن - خورمكسر",
      "عدن - البريقة",
      "لحج - الحوطة",
      "أبين - زنجبار",
      "شبوة - عتق",
      "حضرموت - المكلا",
      "حضرموت - سيئون",
      "المهرة - الغيضة",
      "الضالع",
    )

  val defaultSectors =
    listOf(
      "قطاع المنصورة والشيخ عثمان",
      "قطاع كريتر والمعلا والتواهي",
      "قطاع خورمكسر ودار سعد",
      "قطاع البريقة والشعب",
      "قطاع لحج وأبين",
      "قطاع شبوة",
      "قطاع حضرموت الساحل والوادي",
      "قطاع المهرة",
    )

  val nectarProducts =
    listOf(
      "رحيق مانجو 250 مل (كرتون 24)",
      "رحيق جوافة 250 مل (كرتون 24)",
      "رحيق فواكه مشكلة 250 مل (كرتون 24)",
      "رحيق برتقال 250 مل (كرتون 24)",
      "رحيق أناناس 250 مل (كرتون 24)",
      "رحيق عائلي مانجو 1 لتر (كرتون 12)",
      "رحيق عائلي مشكل 1 لتر (كرتون 12)",
      "رحيق 500 مل (كرتون 12)",
    )

  val taskCategories =
    listOf("متابعة تحصيل", "زيارة ميدانية", "جرد مخزون", "توزيع دفعة جديدة", "اعتماد كشوفات")
}
