package com.resumescreening.service;

import com.resumescreening.dto.ApplyRequest;
import com.resumescreening.entity.JobPosting;
import com.resumescreening.entity.Question;
import com.resumescreening.entity.Role;
import com.resumescreening.entity.StudentProfile;
import com.resumescreening.entity.Test;
import com.resumescreening.entity.User;
import com.resumescreening.repository.JobPostingRepository;
import com.resumescreening.repository.QuestionRepository;
import com.resumescreening.repository.StudentProfileRepository;
import com.resumescreening.repository.TestRepository;
import com.resumescreening.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Seeds demo data on first startup: 1 admin, 2 recruiters, 5 students with
 * realistic resumes, 3 job postings and 1 screening test with 8 questions.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final StudentProfileRepository profileRepository;
    private final JobPostingRepository jobRepository;
    private final TestRepository testRepository;
    private final QuestionRepository questionRepository;
    private final PasswordEncoder passwordEncoder;
    private final JobService jobService;
    private final StudentService studentService;

    public DataSeeder(UserRepository userRepository,
                      StudentProfileRepository profileRepository,
                      JobPostingRepository jobRepository,
                      TestRepository testRepository,
                      QuestionRepository questionRepository,
                      PasswordEncoder passwordEncoder,
                      JobService jobService,
                      StudentService studentService) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.jobRepository = jobRepository;
        this.testRepository = testRepository;
        this.questionRepository = questionRepository;
        this.passwordEncoder = passwordEncoder;
        this.jobService = jobService;
        this.studentService = studentService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return; // already seeded
        }

        User admin = createUser("Admin", "admin@demo.com", "admin123", Role.ADMIN);
        User recruiter1 = createUser("Ananya Iyer", "recruiter1@demo.com", "rec123", Role.RECRUITER);
        User recruiter2 = createUser("Vikram Rao", "recruiter2@demo.com", "rec123", Role.RECRUITER);

        User aarav = createStudent("Aarav Sharma", "student1@demo.com", "stu123",
                "9876543210", "CMR Institute of Technology, Hyderabad",
                "B.Tech Data Science", 2026, 8.4, RESUME_AARAV);
        User priya = createStudent("Priya Nair", "student2@demo.com", "stu123",
                "9876543211", "NIT Warangal",
                "B.Tech Computer Science", 2026, 8.9, RESUME_PRIYA);
        User rohan = createStudent("Rohan Verma", "student3@demo.com", "stu123",
                "9876543212", "Osmania University, Hyderabad",
                "B.Sc Computer Science", 2025, 7.6, RESUME_ROHAN);
        User sneha = createStudent("Sneha Reddy", "student4@demo.com", "stu123",
                "9876543213", "JNTU Hyderabad",
                "B.Tech Information Technology", 2026, 8.1, RESUME_SNEHA);
        User arjun = createStudent("Arjun Mehta", "student5@demo.com", "stu123",
                "9876543214", "IIIT Hyderabad",
                "B.Tech Computer Science", 2027, 8.6, RESUME_ARJUN);

        JobPosting javaJob = createJob(recruiter1,
                "Java Backend Developer (Fresher)",
                "TechSolutions Pvt Ltd",
                "We are hiring fresher Java backend developers to build and maintain REST APIs " +
                        "for our microservices platform. You will work with Spring Boot, MySQL and Git " +
                        "in an Agile team, write JUnit tests, and collaborate with frontend developers.",
                "Java, Spring Boot, MySQL, REST API, Git, SQL, JUnit", 60.0,
                "Tech Solutions, near ORR, Nanakramguda, Hyderabad",
                "https://www.google.com/maps/search/?api=1&query=Nanakramguda+Hyderabad");
        JobPosting reactJob = createJob(recruiter1,
                "React Frontend Developer (Fresher)",
                "PixelCraft Studios",
                "Looking for fresher frontend developers to build responsive user interfaces with " +
                        "React, JavaScript, HTML and CSS. You will consume REST APIs, use Git for " +
                        "version control, and work closely with designers and backend engineers.",
                "JavaScript, React, HTML, CSS, REST API, Git", 60.0,
                "Innovation Tower, Hitech City, Hyderabad",
                "https://www.google.com/maps/search/?api=1&query=HITEC+City+Hyderabad");
        JobPosting pythonJob = createJob(recruiter2,
                "Python / AI Engineer (Fresher)",
                "DataMinds AI Labs",
                "Fresher opening for a Python engineer interested in AI. You will build data pipelines " +
                        "with Python, Pandas and NumPy, train Machine Learning models with scikit-learn, " +
                        "and expose them through Flask REST API services backed by SQL databases.",
                "Python, Machine Learning, Pandas, NumPy, SQL, Flask, scikit-learn", 60.0,
                "Cyber Towers, Madhapur, Hyderabad",
                "https://www.google.com/maps/search/?api=1&query=Cyber+Towers+Madhapur+Hyderabad");

        createTest(javaJob, "Java Backend Screening Test", 20, 5.0, 8.0);

        // Simulate applications: only applicants enter the matching funnel.
        applyForJob(aarav, javaJob, "9876543210", 8.4, "B.Tech Data Science");
        applyForJob(sneha, javaJob, "9876543213", 8.1, "B.Tech Information Technology");
        applyForJob(priya, pythonJob, "9876543211", 8.9, "B.Tech Computer Science");
        applyForJob(arjun, pythonJob, "9876543214", 8.6, "B.Tech Computer Science");
        applyForJob(rohan, reactJob, "9876543212", 7.6, "B.Sc Computer Science");

        System.out.println("[DataSeeder] Demo data seeded: 1 admin, 2 recruiters, 5 students, 3 jobs, 1 test.");
    }

    private User createUser(String name, String email, String password, Role role) {
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);
        return userRepository.save(user);
    }

    private User createStudent(String name, String email, String password,
                               String phone, String college, String degree,
                               int graduationYear, double cgpa, String resumeText) {
        User user = createUser(name, email, password, Role.STUDENT);
        StudentProfile profile = new StudentProfile();
        profile.setUser(user);
        profile.setPhone(phone);
        profile.setCollege(college);
        profile.setDegree(degree);
        profile.setGraduationYear(graduationYear);
        profile.setCgpa(cgpa);
        profile.setResumeText(resumeText);
        profileRepository.save(profile);
        return user;
    }

    private void applyForJob(User student, JobPosting job, String phone, double cgpa, String course) {
        studentService.applyForJob(student, job.getId(),
                new ApplyRequest(student.getName(), phone, student.getEmail(), cgpa, course, null));
    }

    private JobPosting createJob(User recruiter, String title, String companyName, String description,
                                 String requiredSkills, double threshold,
                                 String location, String mapLink) {
        JobPosting job = new JobPosting();
        job.setTitle(title);
        job.setCompanyName(companyName);
        job.setDescription(description);
        job.setRequiredSkills(requiredSkills);
        job.setShortlistThreshold(threshold);
        job.setLocation(location);
        job.setMapLink(mapLink);
        job.setCreatedBy(recruiter);
        job.setCreatedAt(LocalDateTime.now());
        jobRepository.save(job);
        jobService.recomputeMatches(job);
        return job;
    }

    private void createTest(JobPosting job, String title, int durationMinutes,
                            double cutoffMarks, double totalMarks) {
        Test test = new Test();
        test.setJob(job);
        test.setTitle(title);
        test.setDurationMinutes(durationMinutes);
        test.setCutoffMarks(cutoffMarks);
        test.setTotalMarks(totalMarks);
        testRepository.save(test);

        addQuestion(test, "Which of the following is a correct way to create a Spring Boot REST controller?",
                "@Controller class with @RequestMapping", "@RestController class with @GetMapping methods",
                "A plain Java class with main()", "@Component with @Autowired fields", "B", 1.0);
        addQuestion(test, "In Java, which collection does NOT allow duplicate elements?",
                "ArrayList", "LinkedList", "HashSet", "Vector", "C", 1.0);
        addQuestion(test, "What does the SQL statement SELECT * FROM users WHERE age > 21 do?",
                "Deletes users older than 21", "Returns all columns of users older than 21",
                "Updates the age column", "Creates a new table", "B", 1.0);
        addQuestion(test, "Which HTTP method is conventionally used to create a new resource in a REST API?",
                "GET", "PUT", "DELETE", "POST", "D", 1.0);
        addQuestion(test, "What is the purpose of the @Autowired annotation in Spring?",
                "To enable automatic dependency injection", "To start the embedded server",
                "To map HTTP requests", "To create database tables", "A", 1.0);
        addQuestion(test, "Which keyword in Java is used to handle exceptions?",
                "throws only", "try-catch", "final", "static", "B", 1.0);
        addQuestion(test, "In Git, which command stages all modified files for commit?",
                "git push", "git add .", "git merge", "git clone", "B", 1.0);
        addQuestion(test, "What is a primary key in a MySQL table?",
                "A column that uniquely identifies each row", "The first column of the table",
                "A column that stores passwords", "An index on all columns", "A", 1.0);
    }

    private void addQuestion(Test test, String text, String a, String b, String c, String d,
                             String correct, double marks) {
        Question q = new Question();
        q.setTest(test);
        q.setText(text);
        q.setOptionA(a);
        q.setOptionB(b);
        q.setOptionC(c);
        q.setOptionD(d);
        q.setCorrectOption(correct);
        q.setMarks(marks);
        questionRepository.save(q);
    }

    // ---------------- Sample resumes ----------------

    private static final String RESUME_AARAV = """
            Aarav Sharma
            Hyderabad, Telangana | aarav.sharma@example.com | +91-9876543210
            B.Tech Data Science, CMR Institute of Technology Hyderabad, 2026 (CGPA 8.4)

            SUMMARY
            Final-year engineering student with hands-on experience building Java backend
            applications using Spring Boot and MySQL.

            PROJECTS
            - Smart Campus Placement System: REST API built with Java and Spring Boot,
              MySQL database with JPA/Hibernate, tested with JUnit and Mockito. Used Git
              and GitHub for version control, Maven for builds.
            - Graphical Password Authentication Web App: Java servlet-based web app with
              MySQL backend and HTML/CSS frontend.

            INTERNSHIP
            Software Engineering Intern, Code Learning Software Services, Hyderabad
            (Jun-Jul 2024). Built Python/Django backend modules and REST API endpoints,
            wrote SQL queries for MySQL.

            SKILLS
            Java, Spring Boot, Spring Framework, JPA, Hibernate, MySQL, SQL, REST API,
            JUnit, Mockito, Maven, Git, GitHub, Python, Django, HTML, CSS, Linux
            """;

    private static final String RESUME_PRIYA = """
            Priya Nair
            Kochi, Kerala | priya.nair@example.com | +91-9876543211
            B.Tech Computer Science, NIT Warangal, 2026 (CGPA 8.9)

            SUMMARY
            Computer science undergraduate focused on Python, data analysis and
            machine learning.

            PROJECTS
            - Crop Recommendation System: Machine Learning model built with Python,
              Pandas, NumPy and scikit-learn; trained classification models and evaluated
              with cross-validation. Data Visualization with Matplotlib.
            - Sentiment Analysis on Movie Reviews: NLP pipeline using Python, Pandas and
              scikit-learn; TF-IDF features with Logistic Regression.

            INTERNSHIP
            Data Analytics Intern (Deloitte simulation). Cleaned datasets with Pandas,
            built dashboards, presented Data Analysis findings.

            SKILLS
            Python, Pandas, NumPy, scikit-learn, Machine Learning, Data Analysis,
            Data Visualization, Statistics, SQL, Flask, Git, Excel, Jupyter
            """;

    private static final String RESUME_ROHAN = """
            Rohan Verma
            Hyderabad, Telangana | rohan.verma@example.com | +91-9876543212
            B.Sc Computer Science, Osmania University Hyderabad, 2025

            SUMMARY
            Frontend-leaning developer with experience in React, JavaScript and Node.js.

            PROJECTS
            - E-commerce Storefront: Responsive UI built with React, JavaScript, HTML,
              CSS and Tailwind CSS; integrated REST API endpoints served by a Node.js
              and Express.js backend with MongoDB.
            - Portfolio Website: React single-page app deployed with Git and GitHub.

            SKILLS
            JavaScript, TypeScript, React, HTML, CSS, Tailwind CSS, Bootstrap,
            Node.js, Express.js, REST API, MongoDB, Git, GitHub, Postman, Figma
            """;

    private static final String RESUME_SNEHA = """
            Sneha Reddy
            Hyderabad, Telangana | sneha.reddy@example.com | +91-9876543213
            B.Tech Information Technology, JNTU Hyderabad, 2026 (CGPA 8.1)

            SUMMARY
            Backend developer comfortable with Java, Spring and relational databases,
            with DevOps exposure through Docker and CI/CD.

            PROJECTS
            - Library Management System: Java application using Spring Framework,
              Hibernate and PostgreSQL; Docker containers for local development,
              Jenkins pipeline for CI/CD builds.
            - URL Shortener Service: Microservices-style Java backend with Redis
              caching and REST API endpoints; documented APIs with Postman.

            SKILLS
            Java, Spring Framework, Spring Boot, Hibernate, JPA, PostgreSQL, SQL,
            REST API, Microservices, Docker, Jenkins, CI/CD, Git, GitLab, Linux,
            Postman, Redis, Maven
            """;

    private static final String RESUME_ARJUN = """
            Arjun Mehta
            Bengaluru, Karnataka | arjun.mehta@example.com | +91-9876543214
            B.Tech Computer Science, IIIT Hyderabad, 2027 (CGPA 8.6)

            SUMMARY
            Second-year student exploring deep learning and full-stack Python development.

            PROJECTS
            - Image Classifier: Deep Learning model with Python, TensorFlow and Keras;
              data preprocessing with NumPy and Pandas.
            - Notes App: Flask backend with SQLite, HTML/CSS/JavaScript frontend;
              deployed on a Linux VPS with Nginx.

            SKILLS
            Python, TensorFlow, PyTorch, Deep Learning, Machine Learning, Pandas,
            NumPy, Flask, Django, SQL, SQLite, JavaScript, HTML, CSS, Git, Linux, Nginx
            """;
}
