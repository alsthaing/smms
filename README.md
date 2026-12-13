# Social Media Management System (SMMS)

**Module:** CS5003NI – Data Structure and Specialist Programming  
**Academic Year:** 2026/2027  
**Architecture:** Model–View–Controller (MVC) with Strict Multi-User Workspace Isolation & Role Separation  
**Core Stack:** Java (OOP), Java Swing GUI, Java Collections Framework, RFC-4180 CSV Persistence, Apache Ant

---

## 1. Strict Role Separation & Per-User Data Isolation

### Non-Admin User (`USER` Role &rarr; `UserDashboard.java`) — *Social Media Management*
- Every non-admin user has **their own 100% isolated private post workspace** (`ownerUsername` on every `Post`).
- Newly registered users start with **0 posts, 0 engagement, an empty `Queue<Post>`, and an empty `Stack<Post>`** — they never see another user's posts!
- Non-admin users perform full Social Media Management across 4 distinct pages:
  1. **Home Dashboard (`HomeScreen`):** Personal KPIs (Total, Draft, Scheduled, Published, This Week, Total Engagement), personal FIFO `Queue<Post>` (latest 5 posts), and personal Platform Distribution.
  2. **Post Management:** Full personal Post CRUD (`+ Add Post`, `Edit Post`, `Delete Post`, `View Post Details`), personal LIFO `Stack<Post>` **Undo Last Action**, and `Refresh`.
  3. **Search & Sort (`SearchSortPanel`):** Separate standalone page for Binary Search (Exact Title & Exact Date), Linear Search (Partial Title, Caption, Date), Platform/Status filtering, and manual **Insertion Sort**, **Selection Sort**, or **Binary Sort** on their own posts.
  4. **Platforms Guide:** Read-only directory of supported platforms and caption character limits from `LinkedList<Platform>`.

### Administrator (`ADMIN` Role &rarr; `AdminDashboard.java`) — *User & System Governance*
- Administrators do **NOT** write or edit users' social media posts. Instead, Administrators govern **User Accounts** and **Global Platforms** across 4 distinct admin pages:
  1. **System Overview:** Total Registered Users, Non-Admin Creators, Active vs Suspended Accounts, Global Platforms, Total Stored User Posts, FIFO `Queue<User>` (Recently Registered Users), and a **Per-User Isolated Workspace Post Counts** chart.
  2. **User Management:** Full User Account CRUD (`+ Create User`, `Edit User / Reset Password`, `Suspend / Activate` login access, `Delete User`) and LIFO `Stack<User>` **Undo User Action**.
  3. **User Search & Sort:** Separate standalone page with Binary Search by Exact Username, Linear Search by Name/Username/Email, Role & Account Status filtering, and manual **Insertion Sort**, **Selection Sort**, or **Binary Sort** on user accounts.
  4. **Platform Management (`PlatformManagementPanel`):** Add or remove global social media platforms in `LinkedList<Platform>`.

---

## 2. Building & Running

### Apache Ant
```powershell
ant clean
ant compile
ant jar
ant run
ant test
```

### Pre-Built Executable JAR
```powershell
java -jar SMMS.jar
```

### Demo Accounts (`data/users.csv`)
| Role | Username | Password | Initial Workspace State |
| :--- | :--- | :--- | :--- |
| **Social Media User** | `creator` | `user123` | **8 sample posts** pre-loaded in `@creator`'s isolated workspace |
| **Social Media User** | `tech_society` | `tech123` | **0 posts** (clean isolated workspace) |
| **Social Media User** | `cafe_nepal` | `cafe123` | **0 posts** (clean isolated workspace) |
| **Suspended User** | `music_club` | `music123` | Login blocked until reactivated by Admin |
| **User Mgmt Admin** | `admin` | `admin123` | Opens User & System Administration Console (5 user accounts loaded) |

*(Or click **Register New User Account** on the login screen to create a fresh non-admin account with 0 posts.)*
