# JWS Session 20 - Bai 1

Ung dung Spring Boot demo co che xac thuc JWT voi Access Token, Refresh Token va bang `tokens` de thu hoi token.

## Cong nghe

- Spring Boot, Spring Security, Spring Data JPA
- MySQL mac dinh qua `application.properties`
- Hibernate `ddl-auto=update` tu dong sinh bang va `DataInitializer` tao du lieu mau

## Chay ung dung

Tao database MySQL `jws_session20_bai1`, sau do chay:

```bash
./gradlew bootRun
```

Co the doi thong tin ket noi bang bien moi truong `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.

Tai khoan mau:

- `admin` / `admin123` voi `ROLE_ADMIN`, `ROLE_STAFF`
- `staff` / `staff123` voi `ROLE_STAFF`

## Bao cao ngan

Access Token duoc dung de truy cap API nghiep vu trong thoi gian ngan, vi du 15 phut. Token nay duoc gui trong header `Authorization: Bearer ...`, nen client nen luu trong bo nho tam thoi hoac noi it bi truy cap boi JavaScript. Refresh Token co vong doi dai hon, vi du 7 ngay, chi dung de xin Access Token moi tai `/api/auth/refresh`; phia client nen luu an toan hon, uu tien HttpOnly/Secure cookie neu ung dung web co backend cung mien.

Neu Access Token bi lo, ke tan cong co the goi API cho den khi token het han. Thiet ke bang `tokens` giup giam rui ro nay vi moi request khong chi kiem tra chu ky va han JWT, ma con truy van database de dam bao token chua bi `revoked` hoac `expired`. Khi logout, he thong danh dau toan bo token dang hieu luc cua nhan su thanh `revoked = true`, `expired = true`, nen Access Token cu bi vo hieu hoa ngay lap tuc du JWT van con thoi gian song.

Neu Refresh Token bi lo, rui ro lon hon vi ke tan cong co the tao Access Token moi trong nhieu ngay. Vi vay Refresh Token cung duoc luu trong bang `tokens` va bat buoc kiem tra `revoked`, `expired` khi refresh. Khi phat hien token khong hop le hoac nhan su logout, co revoked giup he thong thu hoi phien lam viec ma khong xoa cung du lieu, van giu duoc lich su de audit.
