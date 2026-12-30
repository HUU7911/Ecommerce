# 📱 ONETECH PHONE - Hệ Thống Bán Lẻ Đồ Công Nghệ Chính Hãng

Dự án giao diện website thương mại điện tử **ONETECH PHONE** được thiết kế hiện đại, tối ưu trải nghiệm người dùng (UI/UX) trên cả máy tính và thiết bị di động (Responsive). Toàn bộ các trang đều được xây dựng dưới dạng file **HTML đơn lẻ (Single-file)** tích hợp **Tailwind CSS**, **Font Awesome 6**, **Google Fonts (Inter)** và **Chart.js** nên có thể mở và chạy trực tiếp trên trình duyệt mà không cần cài đặt môi trường phức tạp.

---

## 📁 Cấu trúc các màn hình đã thiết kế

| Tên file | Màn hình | Mô tả chức năng chính |
| :--- | :--- | :--- |
| **`index.html`** | Trang chủ (Home) | Thanh điều hướng cố định, tìm kiếm trực tiếp, slider banner tự động, danh mục nhanh, khu vực **Flash Sale** có đồng hồ đếm ngược, sản phẩm nổi bật lọc theo thương hiệu, tin tức công nghệ và ngăn kéo giỏ hàng (Slide-over Cart Drawer). |
| **`products.html`** | Danh sách sản phẩm | Hiển thị toàn bộ kho sản phẩm với đầy đủ thông số (SKU, thương hiệu, tồn kho, lượt bán, đánh giá). Hỗ trợ lọc theo **loại sản phẩm** (Điện thoại, Ốp lưng, Cáp sạc, Củ sạc, Laptop, Tai nghe), **khoảng giá** (nút chọn nhanh + thanh trượt giá tối đa), sắp xếp và chuyển đổi **dạng lưới / danh sách**. |
| **`product-detail.html`** | Chi tiết sản phẩm | Bộ sưu tập ảnh sản phẩm (thumbnail chuyển ảnh), chọn phiên bản **dung lượng & màu sắc** tự động cập nhật giá, ưu đãi độc quyền, tabs thông tin (**Đặc điểm nổi bật / Thông số kỹ thuật / Đánh giá**), mua ngay/thêm vào giỏ và sản phẩm liên quan. |
| **`cart.html`** | Giỏ hàng & Thanh toán | Chọn/bỏ chọn từng sản phẩm, tăng/giảm số lượng, xóa sản phẩm, form thông tin nhận hàng, chọn phương thức thanh toán (**COD / Chuyển khoản QR / Trả góp 0%**), áp dụng mã giảm giá (`ONETECH500`, `FREESHIP`) và modal xác nhận đặt hàng thành công. |
| **`profile.html`** | Hồ sơ cá nhân (Profile) | Quản lý 3 phân hệ riêng biệt: **Thông tin tổng quan** (họ tên, SĐT, email, ngày sinh, giới tính), **Địa chỉ nhận hàng** (thêm/xóa/đặt mặc định) và **Phương thức thanh toán** (liên kết thẻ Visa, MoMo, VNPay QR, gỡ liên kết/đặt mặc định). |
| **`admin.html`** | Trang quản trị (Admin) | Bảng điều khiển toàn diện với **biểu đồ Chart.js** (xu hướng số lượng đơn hàng, tỷ trọng trạng thái đơn, số lượng mua theo từng mặt hàng) và 7 phân hệ quản lý: **Dashboard, Đơn hàng, Sản phẩm, Người dùng, Chat hỗ trợ, Quảng cáo & Banner, Khuyến mại & Voucher**. |

---

## 🎨 Hệ thống thiết kế (Design System)

* **Màu chủ đạo (Brand Primary):** `#0066FF` (Xanh dương công nghệ) / Hover: `#0052CC`
* **Màu nhấn (Accent / Promo):** `#FF5500` (Cam nổi bật cho giá bán, Flash Sale, Voucher và nút CTA)
* **Màu nền (Surface):** `#F4F6F8` (Xám nhạt sạch sẽ, tạo độ tương phản tốt cho các thẻ sản phẩm màu trắng)
* **Màu Sidebar Admin:** `#0F172A` (Xanh đen Slate đậm)
* **Font chữ:** `Inter` (Google Fonts) — hiện đại, dễ đọc với tiếng Việt.
* **Thư viện sử dụng qua CDN:**
  * [Tailwind CSS](https://tailwindcss.com/) — Tạo kiểu giao diện nhanh và responsive.
  * [Font Awesome 6](https://fontawesome.com/) / [Lucide Icons](https://lucide.dev/) — Hệ thống icon đồng bộ.
  * [Chart.js](https://www.chartjs.org/) — Vẽ biểu đồ tương tác cho trang quản trị `admin.html`.

---

## 🚀 Hướng dẫn sử dụng

1. Tạo một thư mục dự án trên máy tính, ví dụ: `onetech-phone/`.
2. Lưu các đoạn mã HTML tương ứng vào đúng tên file (`index.html`, `products.html`, `product-detail.html`, `cart.html`, `profile.html`, `admin.html`) trong cùng thư mục đó.
3. Mở file **`index.html`** bằng trình duyệt web bất kỳ (Chrome, Edge, Firefox, Safari) để bắt đầu trải nghiệm và điều hướng qua lại giữa các trang.
4. *Lưu ý:* Cần có kết nối Internet để tải Tailwind CSS, Font Awesome, Google Fonts, Chart.js và hình ảnh minh họa từ Unsplash.

---

## ✨ Điểm nổi bật & Hướng phát triển tiếp theo

* **Tính tương tác thực tế:** Tất cả các nút lọc, tìm kiếm, thêm/xóa giỏ hàng, đổi trạng thái đơn hàng, chat hỗ trợ, tạo sản phẩm/voucher/địa chỉ đều đã được lập trình sẵn bằng JavaScript.
* **Gợi ý mở rộng:**
  * Sử dụng `localStorage` để đồng bộ dữ liệu giỏ hàng và đơn hàng giữa `index.html`, `products.html`, `product-detail.html` và `cart.html`.
  * Tách riêng phần CSS/JS và kết nối Backend/API thực tế (Node.js, PHP/Laravel, hoặc Firebase) cùng cơ sở dữ liệu (MySQL/MongoDB).

---
© 2026 **ONETECH PHONE**. Giao diện thiết kế phục vụ mục đích phát triển website thương mại điện tử công nghệ.