package ru.simplex2.vkid_spring_security.vk;

import java.time.LocalDate;


/**
 * Модель пользователя VK.
 */
public class VkUser {
    /**
     * Идентификатор.
     */
    private Long userId;
    /**
     * Имя.
     */
    private String firstName;
    /**
     * Фамилия.
     */
    private String lastName;
    /**
     * Ссылка на фото профиля
     */
    private String avatar;
    /**
     * Пол.
     * (1 — женский, 2 — мужской, 0 — пол не указан)
     */
    private Integer sex;
    /**
     * Статус верификации пользователя.
     * (Синяя галочка рядом с именем пользователя,
     * которая выдается известным личностям:
     * музыкантам, блогерам, спортсменам, и.т.д.
     * Возможные значения:
     * true — верифицирован, false — не верифицирован
     */
    private boolean verified;
    /**
     * День рождения.
     * Формат: 16.01.1995
     */
    private LocalDate birthday;
    /**
     * Электронная почта.
     */
    private String email;
    /**
     * Телефон.
     */
    private String phone;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getAvatar() {
        return avatar;
    }

    public void setAvatar(String avatar) {
        this.avatar = avatar;
    }

    public Integer getSex() {
        return sex;
    }

    public void setSex(Integer sex) {
        this.sex = sex;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }

    public LocalDate getBirthday() {
        return birthday;
    }

    public void setBirthday(LocalDate birthday) {
        this.birthday = birthday;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
