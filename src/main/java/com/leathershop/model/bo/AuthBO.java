package com.leathershop.model.bo;

import com.leathershop.model.bean.User;
import com.leathershop.model.dao.UserDAO;
import com.leathershop.util.PasswordUtil;

import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.Locale;
import java.util.regex.Pattern;

public class AuthBO {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^[0-9+()\\s.-]{8,20}$");

    private final UserDAO userDAO = new UserDAO();

    public User login(String email, String password) throws SQLException {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ email và mật khẩu.");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        User user = userDAO.findByEmail(normalizedEmail);
        if (user == null || !PasswordUtil.verify(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Email hoặc mật khẩu không chính xác.");
        }
        return user;
    }

    public User register(String fullName, String email, String password, String phone, String address) throws SQLException {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập họ và tên.");
        }
        String trimmedName = fullName.trim();
        if (trimmedName.length() > 120) {
            throw new IllegalArgumentException("Họ và tên không được vượt quá 120 ký tự.");
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập địa chỉ email.");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.length() > 150 || !EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new IllegalArgumentException("Địa chỉ email không đúng định dạng.");
        }

        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Mật khẩu phải có tối thiểu 6 ký tự.");
        }
        if (password.length() > 72) {
            throw new IllegalArgumentException("Mật khẩu không được vượt quá 72 ký tự.");
        }

        String trimmedPhone = phone != null ? phone.trim() : "";
        if (!trimmedPhone.isEmpty() && !PHONE_PATTERN.matcher(trimmedPhone).matches()) {
            throw new IllegalArgumentException("Số điện thoại không hợp lệ.");
        }

        String trimmedAddress = address != null ? address.trim() : "";
        if (trimmedAddress.length() > 255) {
            throw new IllegalArgumentException("Địa chỉ giao hàng không được vượt quá 255 ký tự.");
        }

        if (userDAO.findByEmail(normalizedEmail) != null) {
            throw new IllegalArgumentException("Email này đã được đăng ký tài khoản.");
        }

        User user = new User();
        user.setFullName(trimmedName);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(PasswordUtil.hash(password));
        user.setPhone(trimmedPhone);
        user.setAddress(trimmedAddress);
        user.setRole(User.ROLE_CUSTOMER);

        try {
            userDAO.create(user);
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new IllegalArgumentException("Email này đã được đăng ký tài khoản.");
        }
        return user;
    }

    public User getUserById(long id) throws SQLException {
        if (id <= 0) {
            return null;
        }
        return userDAO.findById(id);
    }
}
