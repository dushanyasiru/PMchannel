# IT Systems — project tracker

A small web app that shows all IT Systems projects, grouped by system and color-coded by priority, along with a dashboard.
There is **no database**. All data lives in one Excel workbook, `data/delivery-channel.xlsx`.

Stack (same as the LMS): Spring Boot 3.3 (Java 17, Maven), Spring Security + JWT, and a no-build React frontend served from `src/main/resources/static`.

## Run it

```
mvn spring-boot:run
```

Open http://localhost:8060. Teammates on the same network can open `http://<your-pc-name-or-ip>:8060`.
If Windows Firewall asks, allow Java on private networks.

On first start the app creates `data/delivery-channel.xlsx` with sample projects. Delete the sample rows in the app
(editor login) or in Excel once you enter real projects. Deleting the whole file brings the samples back on the next start.

To build a single jar instead: `mvn package`, then `java -jar target/delivery-channel-0.0.1.jar`.

## Logins and access

Every PM has their own login. The first time the app starts it creates one **super user**: `admin` / `admin@123`
(change that password in the app, top right "Password", or set `app.users.admin.password` before the first start).

| Access level | Can |
|---|---|
| **Super user** | Everything: view and edit all projects and activities, reassign a project to another PM, manage systems, add / disable / delete PM logins, reset passwords |
| **Normal user** | View everything. Add projects (they become the owner) and fully edit / delete **their own** projects. Other PMs' projects are view-only. |

Add PMs from the **Users** tab (super user only): full name, username, access level (Normal / Super) and a temporary password.
Logins live in `data/users.json` (passwords are hashed), not in the Excel workbook. Sessions last 12 hours; disabling a user or changing their
access level takes effect on their next request.

## The workbook

| Sheet | Columns |
|---|---|
| **Projects** | ID, System, Project, About, Status, Priority, Start Date, Target Date, Pending Reason, Next Action, Last Update, Remarks, Updated At, Updated By |
| **Activities** | ID, Date, System, Activity, Project, Notes |

- **System**: Main Switch, WePay, Prime, Google Pay, Capex, Check-Deposit, API-Server, Others
- **Status**: Ongoing, Pending, Completed. Pending needs a Pending Reason.
- **Priority**: Critical, High, Medium, Low
- **Activities → Project**: the project's name, which links the activity to that project.

You can edit the file directly in Excel. System, Status and Priority have dropdowns. You can leave **ID** blank on new
rows and the app fills it in. Columns are matched by header name, so you can reorder them, but keep the header text.
The app picks up your changes on the next page refresh, and the page also refreshes itself every minute.

**Close the file in Excel before saving from the app.** Windows locks open workbooks, so while the file is open the app shows
*"close delivery-channel.xlsx in Excel and try again"* and nothing is changed. Before every save, the previous version is kept as
`data/delivery-channel.xlsx.bak`.

## Settings (`application.properties`)

| Key | Default | |
|---|---|---|
| `server.port` | `8060` | 8080 is often taken by other local apps |
| `app.workbook` | `data/delivery-channel.xlsx` | can point to a shared folder path |
| `app.users.viewer.password` / `app.users.editor.password` | see above | |
| `app.jwt.secret` | *(blank = random each start)* | |
| `app.jwt.expiration-hours` | `12` | |
