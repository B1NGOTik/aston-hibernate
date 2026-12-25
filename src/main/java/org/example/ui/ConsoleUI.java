
package org.example.ui;

import org.example.dao.UserDao;
import org.example.model.User;
import org.example.service.UserService;
import org.example.service.UserServiceImpl;
import org.example.utils.HibernateSessionFactoryUtil;

import java.util.Scanner;
import java.sql.Timestamp;

public class ConsoleUI {

    private final UserDao userDao = new UserDao(HibernateSessionFactoryUtil.getSessionFactory());
    private final UserService userService = new UserServiceImpl(userDao);
    private final Scanner scanner = new Scanner(System.in);

    public void start() {
        while (true) {
            System.out.println("1. Найти пользователя по ID");
            System.out.println("2. Добавить пользователя");
            System.out.println("3. Изменить пользователя");
            System.out.println("4. Удалить пользователя");
            System.out.println("0. Выход");
            System.out.print("Выберите действие: ");

            int choice = readInt();

            switch (choice) {
                case 1:
                    findUser();
                    break;
                case 2:
                    saveUser();
                    break;
                case 3:
                    updateUser();
                    break;
                case 4:
                    removeUser();
                    break;
                case 0:
                    System.out.println("Завершение программы");
                    return;
                default:
                    System.out.println("Некорректный пункт меню!");
            }
        }
    }

    private void findUser() {
        System.out.print("Введите ID пользователя: ");
        Long id = readLong();

        User user = userService.findUserById(id);

        if (user != null) {
            System.out.println("\nПользователь найден:");
            printUser(user);
        } else {
            System.out.println("Пользователь не найден!");
        }
    }

    private void saveUser() {
        System.out.println("\n--- Добавление пользователя ---");

        User user = new User();

        System.out.print("Введите имя: ");
        user.setName(scanner.nextLine());

        System.out.print("Введите возраст: ");
        user.setAge(readInt());

        System.out.print("Введите email: ");
        user.setEmail(scanner.nextLine());

        // Дата создания
        user.setCreatedAt(new Timestamp(System.currentTimeMillis()));

        User savedUser = userService.saveUser(user);

        System.out.println("\nПользователь успешно добавлен!");
        printUser(savedUser);
    }

    private void updateUser() {
        System.out.print("Введите ID пользователя: ");
        Long id = readLong();

        User user = userService.findUserById(id);

        if (user == null) {
            System.out.println("Пользователь не найден!");
            return;
        }

        System.out.println("\nТекущие данные:");
        printUser(user);

        System.out.print("Введите новое имя: ");
        user.setName(scanner.nextLine());

        System.out.print("Введите новый возраст: ");
        user.setAge(readInt());

        System.out.print("Введите новый email: ");
        user.setEmail(scanner.nextLine());

        userService.updateUser(user);

        System.out.println("Данные успешно обновлены!");
    }

    private void removeUser() {
        System.out.print("Введите ID пользователя: ");
        Long id = readLong();

        User user = userService.findUserById(id);

        if (user == null) {
            System.out.println("Пользователь не найден!");
            return;
        }

        System.out.println("\nПользователь для удаления:");
        printUser(user);

        System.out.print("Вы действительно хотите удалить пользователя? (да/нет): ");
        String answer = scanner.nextLine();

        if (answer.equalsIgnoreCase("да")) {
            userService.removeUser(id);
            System.out.println("Пользователь успешно удалён!");
        } else {
            System.out.println("Удаление отменено.");
        }
    }

    private void printUser(User user) {
        System.out.println("-----------------------------");
        System.out.println("ID: " + user.getUserId());
        System.out.println("Имя: " + user.getName());
        System.out.println("Возраст: " + user.getAge());
        System.out.println("Email: " + user.getEmail());
        System.out.println("Дата создания: " + user.getCreatedAt());
        System.out.println("-----------------------------");
    }

    private int readInt() {
        while (true) {
            try {
                return Integer.parseInt(scanner.nextLine());
            } catch (NumberFormatException e) {
                System.out.print("Введите корректное число: ");
            }
        }
    }

    private Long readLong() {
        while (true) {
            try {
                return Long.parseLong(scanner.nextLine());
            } catch (NumberFormatException e) {
                System.out.print("Введите корректный ID: ");
            }
        }
    }
}
