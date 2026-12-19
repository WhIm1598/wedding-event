#!/usr/bin/env python3
"""CR-16: loads one complete sample project into a studio, built from docs/templates/wedding-master-plan.md.

Customer → contract with four packages and a wedding date → five sessions counted back from the wedding day,
as in the template → 30% deposit → items held for the sessions → tasks for the team → contact notes.

It only goes through the admin API, as the studio manager whose login it is given, so every rule of the app
applies. It only adds: when the sample customer's phone already has a contract it stops, so running it again is
safe. The sample packages it needs are created switched off, so they never show on the mobile app.

    python3 deploy/demo-project.py --url https://your.domain --email manager@studio.vn
    (password: --password, or env DEMO_PASSWORD, or asked for)

Standard library only.
"""
import argparse
import datetime
import getpass
import json
import os
import sys
import urllib.error
import urllib.request

PHONE = "0909161616"
COUPLE = "Ngọc Anh & Minh Đức"
ADDRESS = "12 Phan Đình Phùng, Ba Đình, Hà Nội"

# Studio work in the template's cost sheet (2.2), at its "actual" price
PACKAGES = [
    ("Chụp ảnh cưới Pre-wedding (mẫu)", "Pre-wedding", 10_800_000,
     ["1 thợ chụp + 1 makeup", "2 địa điểm", "2 váy + 1 vest", "Album 30x30"]),
    ("Phóng sự Lễ ăn hỏi (mẫu)", "Lễ Ăn Hỏi", 4_500_000, ["1 thợ chụp phóng sự", "Giao toàn bộ file gốc"]),
    ("Phóng sự Tiệc cưới hai nhà (mẫu)", "Phóng sự cưới", 7_200_000,
     ["Tiệc nhà gái và tiệc nhà trai", "1 thợ chụp mỗi tiệc", "Chỉnh sửa 100 ảnh"]),
    ("Makeup cô dâu 3 buổi (mẫu)", "Trang điểm", 8_100_000, ["Lễ ăn hỏi", "Tiệc nhà gái", "Tiệc nhà trai"]),
]

# (days from the wedding day, time, type, place, package index, staff kind) — dates as the template counts them
SESSIONS = [
    (-85, "09:00", "Thử Váy / Vest", "Tại studio", 0, "makeup"),
    (-80, "06:30", "Chụp Pre-wedding", "Hồ Tây và phố cổ Hà Nội", 0, "photo"),
    (-75, "09:00", "Lễ Ăn Hỏi", "Nhà gái — " + ADDRESS, 1, "photo"),
    (-37, "10:00", "Chụp Phóng sự cưới", "Tiệc cưới nhà gái — Trung tâm tiệc cưới Hoa Sen", 2, "photo"),
    (0, "10:45", "Ngày Cưới", "Tiệc cưới nhà trai — Khách sạn Melia Hà Nội", 2, "photo"),
]

# From the template's detailed plan (1.2): what the studio team does, with deadlines counted back from the wedding
TASKS = [
    (-90, "photo", "Chuẩn bị ý tưởng, concept chụp cưới cho Ngọc Anh & Minh Đức"),
    (-82, "makeup", "Chọn và là ủi 2 váy + 1 vest cho buổi chụp Pre-wedding"),
    (-59, "photo", "Chỉnh sửa và gửi khách nghiệm thu ảnh Pre-wedding"),
]

NOTES = [
    ("CALL", "Khách hỏi gói chụp Pre-wedding, cưới hai nhà cách nhau hơn 1 tháng"),
    ("MEETING", "Gặp tại studio: chốt 4 gói, khách muốn chụp ở Hồ Tây lúc bình minh"),
]


class Api:
    def __init__(self, url):
        self.base = url.rstrip("/") + "/api/v1/admin"
        self.token = None

    def call(self, method, path, body=None, ok=(200, 201)):
        req = urllib.request.Request(self.base + path, method=method,
                                     data=None if body is None else json.dumps(body).encode())
        req.add_header("Content-Type", "application/json")
        if self.token:
            req.add_header("Authorization", "Bearer " + self.token)
        try:
            with urllib.request.urlopen(req, timeout=30) as res:
                status, raw = res.status, res.read()
        except urllib.error.HTTPError as e:
            status, raw = e.code, e.read()
        payload = json.loads(raw or b"{}")
        if status not in ok:
            raise ApiError(status, payload.get("code"), payload.get("message"))
        return payload.get("data")


started = False  # set once the script starts writing


class ApiError(Exception):
    def __init__(self, status, code, message):
        super().__init__(f"{status} {code}: {message}")
        self.status = status


def staff_of(staff, kind):
    words = {"photo": ("chụp", "photo"), "makeup": ("trang điểm", "makeup")}[kind]
    working = [s for s in staff if s.get("workStatus") == "WORKING"] or staff
    found = [s for s in working if any(w in (s["position"] + " " + s["name"]).lower() for w in words)]
    return (found or working or [None])[0]


def main():
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--url", required=True, help="the studio's site, e.g. https://demo.example.vn")
    parser.add_argument("--email", required=True, help="a manager of the studio to load into")
    parser.add_argument("--password", default=os.environ.get("DEMO_PASSWORD"))
    args = parser.parse_args()
    api = Api(args.url)
    api.token = api.call("POST", "/auth/login", {
        "email": args.email, "password": args.password or getpass.getpass("Mật khẩu: ")})["accessToken"]

    # a cancelled sample (e.g. after a run that stopped halfway) doesn't count, so the script can load it again
    if any(c["phone"] == PHONE and c["status"] != "CANCELLED" for c in api.call("GET", "/contracts")):
        print(f"Dự án mẫu {COUPLE} đã có (SĐT {PHONE}), không nạp lại. "
              "Muốn nạp lại thì hủy hợp đồng đó trên trang Hợp đồng rồi chạy lại.")
        return

    wedding = datetime.date.today() + datetime.timedelta(days=100)
    day = lambda offset: (wedding + datetime.timedelta(days=offset)).isoformat()

    global started
    started = True  # from here on, a failure leaves part of the sample behind

    # Packages: the sample's own, created switched off so the mobile app never offers them
    existing = {p["name"]: p["id"] for p in api.call("GET", "/packages")}
    package_ids = []
    for name, kind, price, features in PACKAGES:
        if name not in existing:
            created = api.call("POST", "/packages", {"name": name, "type": kind, "price": price, "features": features})
            api.call("PATCH", f"/packages/{created['id']}/active", {"isActive": False})
            existing[name] = created["id"]
        package_ids.append(existing[name])

    # Customer (reused when a run stopped halfway), with the notes of the first contacts
    lead = next((l for l in api.call("GET", "/crm/pipeline?includeLost=true") if l["phone"] == PHONE), None)
    if lead is None:
        lead = api.call("POST", "/crm/customers", {"name": COUPLE, "phone": PHONE, "hasZalo": True,
                                                   "interest": "Chụp cưới trọn gói hai nhà"})
        for channel, content in NOTES:
            api.call("POST", f"/crm/customers/{lead['id']}/activities", {"channel": channel, "content": content})

    total = sum(p[2] for p in PACKAGES)
    contract = api.call("POST", "/contracts", {
        "customerName": COUPLE, "phone": PHONE, "hasZalo": True, "customerAddress": ADDRESS, "eventDate": day(0),
        "items": [{"servicePackageId": pid, "unitPrice": p[2]} for pid, p in zip(package_ids, PACKAGES)],
        "depositAmount": round(total * 0.3),
        "notes": "Dự án mẫu dựng từ Wedding Master Plan (CR-16). Cưới nhà gái trước nhà trai 37 ngày.",
    })

    staff = api.call("GET", "/staff")
    bookings = []
    for offset, time, kind, place, pkg, who in SESSIONS:
        person = staff_of(staff, who)
        body = {"clientName": COUPLE, "phone": PHONE, "type": kind, "eventDate": day(offset), "eventTime": time,
                "venueAddress": place, "contractId": contract["id"], "servicePackageId": package_ids[pkg],
                "staffIds": [person["id"]] if person else []}
        try:
            bookings.append(api.call("POST", "/bookings", body))
        except ApiError as e:
            if e.status != 409:
                raise
            body["staffIds"] = []  # that person is busy then: the studio assigns someone later
            bookings.append(api.call("POST", "/bookings", body))

    # A dress and a suit from the fitting to the pre-wedding shoot, and the wedding dress for the last day
    held = []
    for category, start, end, link in (("DRESS", -85, -80, {"bookingId": bookings[1]["id"]}),
                                       ("SUIT", -85, -80, {"bookingId": bookings[1]["id"]}),
                                       ("DRESS", -1, 1, {"contractId": contract["id"]})):
        free = [a for a in api.call("GET", f"/assets/availability?category={category}&startDate={day(start)}&endDate={day(end)}")
                if a["available"]]
        if free:
            r = api.call("POST", "/assets/booking", {"assetId": free[0]["id"], "rentalStartDate": day(start),
                                                     "rentalEndDate": day(end), **link})
            held.append(r["assetCode"])

    for offset, who, title in TASKS:
        person = staff_of(staff, who)
        if person:
            api.call("POST", f"/staff/{person['id']}/tasks", {"title": title, "dueDate": day(offset),
                                                              "notes": "Dự án mẫu " + contract["contractNumber"]})

    print(f"Đã nạp dự án mẫu {COUPLE}: hợp đồng {contract['contractNumber']}, cưới {day(0)}, "
          f"{len(bookings)} buổi, giữ {', '.join(held) or 'không có món nào trống'}, {len(TASKS)} việc.")


if __name__ == "__main__":
    try:
        main()
    except ApiError as e:
        if not started:
            sys.exit(f"Lỗi: {e}")
        sys.exit(f"Lỗi: {e}\nScript dừng giữa chừng; phần đã nạp vẫn còn. Nếu hợp đồng của {COUPLE} (SĐT {PHONE}) "
                 "đã được tạo, hãy hủy hợp đồng đó trên trang Hợp đồng rồi chạy lại; khách hàng và gói mẫu được dùng lại.")
