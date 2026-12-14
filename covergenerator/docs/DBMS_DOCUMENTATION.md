# MU Cover Generator — DBMS Documentation

অ্যাপে এখন দুই স্তরের ডেটা আছে:

| স্তর | প্রযুক্তি | কাজ |
|---|---|---|
| Cloud | Firebase Firestore (NoSQL) | Teacher list, teacher request, admin approval (আগের মতোই) |
| **Local DBMS** | **SQLite (relational, SQL)** | Teacher search, cover history, student profile, statistics |

Firestore থেকে আসা teacher ডেটা `TeacherDao.syncFromCloud()` দিয়ে SQLite-এ কপি হয়, আর অ্যাপের সব search/filter এখন SQL query দিয়ে চলে।

---

## 1. ER Diagram

```mermaid
erDiagram
    DEPARTMENT   ||--o{ TEACHER         : "has"
    DESIGNATION  |o--o{ TEACHER         : "holds"
    TEACHER      ||--o{ TEACHER_COURSE  : "teaches"
    COURSE       ||--o{ TEACHER_COURSE  : "taught by"
    STUDENT      ||--o{ COVER_HISTORY   : "generates"
    COVER_HISTORY ||--o{ COVER_MEMBER   : "names"
    STUDENT      ||--o{ COVER_MEMBER    : "is member of"
    TEACHER      |o--o{ COVER_HISTORY   : "addressed to"
    COURSE       |o--o{ COVER_HISTORY   : "for"
    REPORT_TYPE  ||--o{ COVER_HISTORY   : "classifies"

    DEPARTMENT {
        int dept_id PK
        text dept_name UK
    }
    DESIGNATION {
        int desig_id PK
        text title UK
    }
    TEACHER {
        int teacher_id PK
        text name
        int desig_id FK
        int dept_id FK
        text source
    }
    COURSE {
        int course_id PK
        text course_code
        text course_title
    }
    TEACHER_COURSE {
        int teacher_id PK, FK
        int course_id PK, FK
    }
    STUDENT {
        text student_id PK
        text name
        text batch
    }
    REPORT_TYPE {
        int type_id PK
        text type_name UK
    }
    COVER_HISTORY {
        int cover_id PK
        text student_id FK
        int teacher_id FK
        int course_id FK
        int type_id FK
        text output_format
    }
    COVER_MEMBER {
        int cover_id PK, FK
        text student_id PK, FK
    }
    COVER_HISTORY_AUDIT {
        int audit_id PK
        int cover_id
        text action
    }
```

`COVER_HISTORY_AUDIT` কোনো FK রাখে না — ইচ্ছা করেই, যাতে মুছে ফেলা cover-এর audit record থেকে যায়। এটা শুধু trigger দিয়ে ভরে।

## 2. Relational Schema

| Table | Primary Key | Foreign Keys | অন্যান্য constraint |
|---|---|---|---|
| department | dept_id | — | dept_name UNIQUE (NOCASE), CHECK non-empty |
| designation | desig_id | — | title UNIQUE (NOCASE) |
| teacher | teacher_id | desig_id → designation (SET NULL), dept_id → department (RESTRICT) | UNIQUE(name, dept_id), source IN ('seed','cloud','manual') |
| course | course_id | — | code থাকলে code UNIQUE, না থাকলে title UNIQUE (partial unique index); code/title অন্তত একটা লাগবে |
| teacher_course | (teacher_id, course_id) | teacher (CASCADE), course (CASCADE) | many-to-many bridge |
| student | student_id | — | CHECK non-empty |
| report_type | type_id | — | type_name UNIQUE |
| cover_history | cover_id | student (CASCADE), teacher (SET NULL), course (SET NULL), report_type (RESTRICT) | output_format IN ('PDF','PNG','SHARE') |
| cover_member (v2) | (cover_id, student_id) | cover_history (CASCADE), student (CASCADE) | group cover-এর অন্য সদস্যরা — cover ↔ student **many-to-many** |
| cover_history_audit | audit_id | — | trigger দিয়ে ভরে |

**Views:** `v_teacher_details` (searchable teacher list), `v_cover_details` (history, সব নাম resolved)
**Triggers:** `trg_student_touch`, `trg_cover_audit_insert`, `trg_cover_audit_delete`
**Indexes:** teacher(name), teacher(dept_id), teacher_course(course_id), cover_history(student_id / teacher_id / generated_at) + দুটো partial unique index on course

## 3. Normalization

আগের Firestore document ছিল একটা flat record:

```
Teachers: { name, designation, department, courseTitle, courseCode }
```

| সমস্যা | উদাহরণ |
|---|---|
| Redundancy | "CSE" প্রতিটা teacher-এ বারবার |
| Update anomaly | "Business Administration" নাম বদলাতে সব record বদলাতে হয় |
| Duplicate teacher | একজন teacher দুটো course পড়ালে তার নাম/পদবী দুবার |
| Typo | "CSE" vs "CSE " vs "cse" আলাদা ডেটা হয়ে যায় |

| Normal Form | কী করা হয়েছে |
|---|---|
| **1NF** | প্রতিটা column atomic, প্রতিটা table-এর PK আছে |
| **2NF** | `course_title` শুধু `course_code`-এর উপর নির্ভর করে → আলাদা `course` table; teacher–course সম্পর্ক bridge table `teacher_course`-এ (composite PK) |
| **3NF** | `department` ও `designation` আলাদা lookup table → transitive dependency নেই (teacher → dept_id → dept_name) |

## 4. DBMS concept → কোডের কোথায়

| Concept | Where |
|---|---|
| DDL (CREATE TABLE/INDEX/VIEW/TRIGGER) | `assets/db/schema.sql` |
| DML (INSERT/UPDATE/DELETE) | `CoverHistoryDao.insertCover()`, `.delete()` |
| SELECT + LIKE + ORDER BY | `TeacherDao.search()`, `CoverHistoryDao.getHistory()` |
| JOIN / LEFT JOIN | `v_teacher_details`, `v_cover_details` |
| GROUP BY / aggregate / LIMIT | `CoverHistoryDao.getStats()` |
| Transaction | `CoverHistoryDao.insertCover()`, `TeacherDao.syncFromCloud()` |
| Constraints (PK, FK, UNIQUE, CHECK, NOT NULL, DEFAULT) | `schema.sql` |
| Referential actions (CASCADE / SET NULL / RESTRICT) | `schema.sql` |
| Trigger + audit table | `trg_cover_audit_*`, `trg_student_touch` |
| View | `v_teacher_details`, `v_cover_details` |
| SQL injection protection | সব জায়গায় `?` parameter binding (string জোড়া লাগানো নেই) |
| Schema versioning / migration | `DB_VERSION = 2`, `onUpgrade()` → `assets/db/migrate_v2.sql` (পুরোনো history থেকে যায়) |
| Group cover (M:N) + `GROUP_CONCAT` | `cover_member`, `v_cover_details`, `CoverHistoryDao.insertCover()` |

## 5. DB Browser for SQLite-এ চালানো (report-এর screenshot-এর জন্য)

1. New Database → `covergen.db`
2. *Execute SQL* ট্যাবে `database/schema.sql` চালান, তারপর `database/seed.sql`, তারপর `database/migrate_v2.sql`
3. তারপর `database/queries.sql` — প্রতিটা query আলাদাভাবে চালিয়ে result দেখান

> `schema.sql` ও `seed.sql`-এ `--#` লেখা লাইনগুলো শুধু comment, অ্যাপ ওগুলো statement আলাদা করতে ব্যবহার করে। DB Browser-এ কোনো সমস্যা হয় না।

## 6. অ্যাপ থেকে ডেটা দেখা

- Drawer → **Cover History** অথবা Settings → **Cover History & Statistics**
- PDF/PNG তৈরি বা Share করলেই একটা `cover_history` row জমা হয়
- Device-এর ডেটাবেস ফাইল দেখতে: Android Studio → *App Inspection* → *Database Inspector* (`cover_generator.db`)

## 7. Project Proposal (group) cover

Report Type থেকে **Project Proposal** বেছে নিলে:

| কী হয় | বিস্তারিত |
|---|---|
| নতুন A4 cover design | সীমানা (border) সহ, বাঁ-দিক সাজানো, underlined *Submitted To / Submitted By*, নিচে বক্সে *Submitted on ...* |
| Group সদস্য | Student Information = Member 1; **+ Add member** দিয়ে আরও ৫ জন পর্যন্ত (নাম + ID); ✕ দিয়ে বাদ |
| Batch / Section | `61st` লিখলে `st` উপরে ছোট (superscript) হয়; Section দিলে `Batch: 61st \|\| Section: E` |
| Department | Group card-এর Department ঘরে `CSE` লিখলে cover-এ `Department of CSE` |
| Database | প্রথম সদস্য `cover_history.student_id`-এ, বাকিরা `cover_member`-এ; History স্ক্রিনে "Group: ..." দেখায় |
