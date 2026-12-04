package com.leathershop.model.bo;

import com.leathershop.model.bean.User;
import com.leathershop.model.dao.UserDAO;
import com.leathershop.util.PasswordUtil;

import java.sql.SQLException;

public class AuthBO {

    private final UserDAO userDAO = new UserDAO();

    public User login(String email, String password) throws SQLException {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ email và mật khẩu.");
        }
        User user = userDAO.findByEmail(email.trim().toLowerCase());
        if (user == null || !PasswordUtil.verify(password, user.getPasswordHash())) {
            throw new IllegalArgumentException("Email hoặc mật khẩu không chính xác.");
        }
        return user;
    }

    public User register(String fullName, String email, String password, String phone, String address) throws SQLException {
        if (fullName == null || fullName.isBlank() || email == null || email.isBlank() || password == null || password.length() < 6) {
            throw new IllegalArgumentException("Họ tên, email hợp lệ và mật khẩu tối thiểu 6 ký tự là bắt buộc.");
        }
        String normalizedEmail = email.trim().toLowerCase();
        if (userDAO.findByEmail(normalizedEmail) != null) {
            throw new IllegalArgumentException("Email này đã được đăng ký tài khoản.");
        }

        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(PasswordUtil.hash(password));
        user.setPhone(phone != null ? phone.trim() : "");
        user.setAddress(address != null ? address.trim() : "");
        user.setRole("CUSTOMER");

        userDAO.create(user);
        return user;
    }

    public User getUserById(long id) throws SQLException {
        return userDAO.findById(id);
    }
}
