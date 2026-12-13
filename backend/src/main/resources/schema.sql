CREATE TABLE IF NOT EXISTS department (
    id INT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(10) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS academic_year (
    id INT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(5) NOT NULL UNIQUE,
    name VARCHAR(50) NOT NULL
);

CREATE TABLE IF NOT EXISTS division (
    id INT AUTO_INCREMENT PRIMARY KEY,
    department_id INT NOT NULL,
    academic_year_id INT NOT NULL,
    name VARCHAR(5) NOT NULL,
    display_name VARCHAR(30) NOT NULL,
    student_strength INT NOT NULL DEFAULT 0,
    UNIQUE (department_id, academic_year_id, name),
    FOREIGN KEY (department_id) REFERENCES department(id),
    FOREIGN KEY (academic_year_id) REFERENCES academic_year(id)
);

CREATE TABLE IF NOT EXISTS division_batch (
    id INT AUTO_INCREMENT PRIMARY KEY,
    division_id INT NOT NULL,
    name VARCHAR(10) NOT NULL,
    batch_strength INT NOT NULL DEFAULT 0,
    UNIQUE (division_id, name),
    FOREIGN KEY (division_id) REFERENCES division(id)
);

CREATE TABLE IF NOT EXISTS subject (
    id INT AUTO_INCREMENT PRIMARY KEY,
    department_id INT NOT NULL,
    code VARCHAR(20),
    name VARCHAR(100) NOT NULL,
    UNIQUE (department_id, name),
    FOREIGN KEY (department_id) REFERENCES department(id)
);

CREATE TABLE IF NOT EXISTS faculty (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL
);

CREATE TABLE IF NOT EXISTS timetable_session (
    id INT AUTO_INCREMENT PRIMARY KEY,
    division_id INT NOT NULL,
    batch_id INT NULL,
    subject_id INT NULL,
    faculty_id INT NULL,
    weekday TINYINT NOT NULL,
    start_time TIME NOT NULL,
    end_time TIME NOT NULL,
    session_type VARCHAR(10) NOT NULL,
    FOREIGN KEY (division_id) REFERENCES division(id),
    FOREIGN KEY (batch_id) REFERENCES division_batch(id),
    FOREIGN KEY (subject_id) REFERENCES subject(id),
    FOREIGN KEY (faculty_id) REFERENCES faculty(id)
);

CREATE TABLE IF NOT EXISTS room (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    type VARCHAR(10) NOT NULL,
    capacity INT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS room_preference (
    id INT AUTO_INCREMENT PRIMARY KEY,
    division_id INT NOT NULL,
    batch_id INT NULL,
    room_id INT NOT NULL,
    priority INT NOT NULL,
    FOREIGN KEY (division_id) REFERENCES division(id),
    FOREIGN KEY (batch_id) REFERENCES division_batch(id),
    FOREIGN KEY (room_id) REFERENCES room(id)
);