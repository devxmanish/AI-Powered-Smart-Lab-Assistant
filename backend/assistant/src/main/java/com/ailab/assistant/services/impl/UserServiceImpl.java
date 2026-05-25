package com.ailab.assistant.services.impl;


import com.ailab.assistant.dtos.*;
import com.ailab.assistant.models.*;
import com.ailab.assistant.repositories.*;
import com.ailab.assistant.services.UserService;
import jakarta.mail.MessagingException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private StudentSubjectRepository studentSubjectRepository;

    @Autowired
    private SubjectRepository subjectRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailServiceImpl emailService;

    @Value("${frontend.url}")
    String frontendUrl;


    @Override
    public User findByUsername(String username) {
        Optional<User> user = userRepository.findByUserName(username);
        return user.orElseThrow(() -> new RuntimeException("User not found with username: " + username));
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @Override
    public User registerUser(User user){
//        if (user.getPassword() != null)
//            user.setPassword(passwordEncoder.encode(user.getPassword()));
//        return userRepository.save(user);
        return null;
    }

    @Override
    public List<TeacherDto> getAllTeachers(Department department) {
        Role role = roleRepository.findByRoleName(AppRole.ROLE_FACULTY)
                .orElseThrow(()-> new RuntimeException("Role not found"));
        List<User> teachers = userRepository.findByRoleAndDepartment(role,department);
        List<TeacherDto> teacherDtos = new ArrayList<>();
        for (User teacher : teachers) {
            teacherDtos.add(new TeacherDto(teacher.getUserId(), teacher.getUserName(), teacher.getEmail()));
        }
        return teacherDtos;
    }

    @Override
    public List<StudentDto> getAllStudents(Department department) {
        Role role = roleRepository.findByRoleName(AppRole.ROLE_STUDENT)
                .orElseThrow(()-> new RuntimeException("Role not found"));
        List<User> students = userRepository.findByRoleAndDepartment(role,department);
        List<StudentDto> studentDtos = new ArrayList<>();
        for (User student : students) {
            studentDtos.add(new StudentDto(student.getUserId(),student.getUserName(), student.getEmail()));
        }
        return studentDtos;
    }

    @Override
    public StudentInitials getInitialsOfStudent(Long studentId) {
        List<StudentSubject> studentSubjectList = studentSubjectRepository.findByStudent_UserId(studentId);
        List<StudentSubjectDto> studentSubjectDtos = new ArrayList<>();
        for (StudentSubject studentSubject : studentSubjectList) {
            studentSubjectDtos.add(new StudentSubjectDto(new SubjectDto(studentSubject.getSubject().getId(),studentSubject.getSubject().getSubjectName(),studentSubject.getSubject().getSubjectCode()),
                    new TeacherDto(studentSubject.getAssignedByTeacher().getUserId(),studentSubject.getAssignedByTeacher().getUserName(),studentSubject.getAssignedByTeacher().getEmail())));
        }

        // All subject associated to student's department
        User student = userRepository.findById(studentId)
                .orElseThrow(()->new RuntimeException("User not found"));
        List<Subject> subjects = subjectRepository.findByDepartment(student.getDepartment());
        List<SubjectDto> subjectsForLearning = new ArrayList<>();
        for (Subject subject : subjects) {
            subjectsForLearning.add(new SubjectDto(subject.getId(), subject.getSubjectName(), subject.getSubjectCode()));
        }

        List<String> categories = List.of("Coding","Textual");
        Map<String, List<SubjectDto>> subjectMapping = Map.of("Coding",subjectsForLearning,
                "Textual",subjectsForLearning);
        return new StudentInitials(studentSubjectDtos, categories, subjectMapping);
    }

    @Override
    public void generatePasswordResetToken(String email) throws MessagingException {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String token = UUID.randomUUID().toString();
        Instant expiryDate = Instant.now().plus(10, ChronoUnit.MINUTES);
        PasswordResetToken resetToken = new PasswordResetToken(token, expiryDate, user);
        passwordResetTokenRepository.save(resetToken);
        String resetUrl = frontendUrl + "reset-password?token=" + token;

        String emailBody =
                "<div style=\"max-width: 600px; margin: 0 auto; background: linear-gradient(to bottom, #ffffff, #f5f5f5); border-radius: 12px; overflow: hidden; box-shadow: 0 4px 16px rgba(0,0,0,0.08); font-family: 'Arial', sans-serif;\">" +
                        "  <!-- Header -->" +
                        "  <div style=\"background: #333333; padding: 24px 30px; text-align: center;\">" +
                        "    <h1 style=\"color: white; margin: 0; font-size: 24px; font-weight: 500; letter-spacing: 0.5px;\">Password Reset</h1>" +
                        "  </div>" +
                        "  <!-- Content -->" +
                        "  <div style=\"padding: 35px 30px; background: white;\">" +
                        "    <p style=\"font-size: 16px; color: #444444; margin-top: 0; line-height: 1.5;\">Hello user,</p>" +
                        "    <p style=\"font-size: 16px; color: #444444; margin-bottom: 25px; line-height: 1.5;\">" +
                        "      We received a request to reset your password for your <strong style=\"color: #555555;\">AI-powered Smart Lab Assistant</strong> account." +
                        "    </p>" +
                        "    <!-- Time notice -->" +
                        "    <div style=\"background-color: #f0f0f0; border-left: 4px solid #999999; padding: 15px; margin-bottom: 25px; border-radius: 4px;\">" +
                        "      <p style=\"margin: 0; font-size: 15px; color: #555555;\">" +
                        "        <strong>Note:</strong> This link is valid for <strong style=\"color: #333333;\">10 minutes</strong> only" +
                        "      </p>" +
                        "    </div>" +
                        "    <!-- Button -->" +
                        "    <div style=\"text-align: center; margin: 30px 0;\">" +
                        "      <a href=\"" + resetUrl + "\" style=\"display: inline-block; background-color: #5fbdff; color: white; padding: 14px 30px; border-radius: 6px; text-decoration: none; font-size: 16px; font-weight: 500; box-shadow: 0 3px 8px rgba(0,0,0,0.15);\">" +
                        "        Reset Password" +
                        "      </a>" +
                        "    </div>" +
                        "    <p style=\"font-size: 15px; color: #666666; margin-bottom: 0; line-height: 1.5;\">" +
                        "      If you did not request this password reset, please ignore this email." +
                        "    </p>" +
                        "  </div>" +
                        "  <!-- Footer -->" +
                        "  <div style=\"background-color: #f5f5f5; padding: 20px; text-align: center; border-top: 1px solid #e0e0e0;\">" +
                        "    <p style=\"font-size: 13px; color: #888888; margin: 0;\">" +
                        "      &copy; 2025 AI-powered Smart Lab Assistant. All rights reserved." +
                        "    </p>" +
                        "  </div>" +
                        "</div>";
        // Send email to user
        emailService.sendEmail(user.getEmail(), "Password Reset Request - Valid for 10 Minutes", emailBody);
    }


    @Override
    public void resetPassword(String token, String newPassword) {
        System.out.println("token: "+ token+ "  and newPassword: " + newPassword);
        PasswordResetToken resetToken = passwordResetTokenRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Invalid password reset token"));

        if (resetToken.isUsed())
            throw new RuntimeException("Password reset token has already been used");

        if (resetToken.getExpiryDate().isBefore(Instant.now()))
            throw new RuntimeException("Password reset token has expired");

        User user = resetToken.getUser();
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
    }

    private UserDTO convertToDto(User user) {
        return new UserDTO(
                user.getUserId(),
                user.getUserName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedDate(),
                user.getUpdatedDate()
        );
    }


}
