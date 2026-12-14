package com.example.data.local

enum class TaskPeriod(val arabicLabel: String) {
  DAILY("المهام اليومية"),
  WEEKLY("المهام الأسبوعية"),
}

enum class TaskPriority(val arabicLabel: String) {
  HIGH("عالية"),
  MEDIUM("متوسطة"),
  LOW("منخفضة"),
}

enum class TaskStatus(val arabicLabel: String) {
  IN_PROGRESS("قيد التنفيذ"),
  COMPLETED("مكتملة"),
  POSTPONED("مؤجلة"),
}

enum class InvoiceDueStatus(val arabicLabel: String) {
  SETTLED("مسددة بالكامل"),
  VALID("ساري"),
  DUE_SOON("قريب الاستحقاق"),
  OVERDUE("متأخر"),
}

enum class ReportPeriodFilter(val arabicLabel: String) {
  WEEKLY("أسبوعي"),
  MONTHLY("شهري"),
  CUSTOM("نطاق مخصص"),
}

enum class ReportTypeFilter(val arabicLabel: String) {
  DISTRIBUTION_SALES("توزيع ومبيعات"),
  COLLECTIONS_DEBTS("تحصيل ومديونيات"),
  TASKS_PROGRESS("إنجاز المهام اليومية والأسبوعية"),
}
