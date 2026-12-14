-- Seed data (reference tables + sample teachers). Same data the app used to hard-code.
INSERT INTO department (dept_name) VALUES ('CSE');
--#
INSERT INTO department (dept_name) VALUES ('EEE');
--#
INSERT INTO department (dept_name) VALUES ('Business Administration');
--#
INSERT INTO department (dept_name) VALUES ('Law and Justice');
--#
INSERT INTO department (dept_name) VALUES ('English');
--#
INSERT INTO designation (title) VALUES ('Professor');
--#
INSERT INTO designation (title) VALUES ('Associate Professor');
--#
INSERT INTO designation (title) VALUES ('Assistant Professor');
--#
INSERT INTO designation (title) VALUES ('Senior Lecturer');
--#
INSERT INTO designation (title) VALUES ('Lecturer');
--#
INSERT INTO report_type (type_name) VALUES ('Assignment');
--#
INSERT INTO report_type (type_name) VALUES ('Lab Report');
--#
INSERT INTO teacher (name, desig_id, dept_id, source) VALUES ('Md. Sariful Islam', (SELECT desig_id FROM designation WHERE title = 'Lecturer'), (SELECT dept_id FROM department WHERE dept_name = 'Law and Justice'), 'seed');
--#
INSERT INTO course (course_code, course_title) VALUES ('GED 119', 'Engineering Ethics and Cyber Law');
--#
INSERT INTO teacher_course (teacher_id, course_id) VALUES ((SELECT t.teacher_id FROM teacher t JOIN department d ON d.dept_id = t.dept_id WHERE t.name = 'Md. Sariful Islam' AND d.dept_name = 'Law and Justice'), (SELECT course_id FROM course WHERE course_code = 'GED 119'));
--#
INSERT INTO teacher (name, desig_id, dept_id, source) VALUES ('Ruhul Amin', (SELECT desig_id FROM designation WHERE title = 'Lecturer'), (SELECT dept_id FROM department WHERE dept_name = 'CSE'), 'seed');
--#
INSERT INTO course (course_code, course_title) VALUES ('STA 215', 'Basic Statistics & Probability');
--#
INSERT INTO teacher_course (teacher_id, course_id) VALUES ((SELECT t.teacher_id FROM teacher t JOIN department d ON d.dept_id = t.dept_id WHERE t.name = 'Ruhul Amin' AND d.dept_name = 'CSE'), (SELECT course_id FROM course WHERE course_code = 'STA 215'));
--#
INSERT INTO teacher (name, desig_id, dept_id, source) VALUES ('Dr. Md. Nazrul Islam', (SELECT desig_id FROM designation WHERE title = 'Professor'), (SELECT dept_id FROM department WHERE dept_name = 'CSE'), 'seed');
--#
INSERT INTO course (course_code, course_title) VALUES ('CSE 121', 'Data Structures');
--#
INSERT INTO teacher_course (teacher_id, course_id) VALUES ((SELECT t.teacher_id FROM teacher t JOIN department d ON d.dept_id = t.dept_id WHERE t.name = 'Dr. Md. Nazrul Islam' AND d.dept_name = 'CSE'), (SELECT course_id FROM course WHERE course_code = 'CSE 121'));
--#
INSERT INTO teacher (name, desig_id, dept_id, source) VALUES ('Dr.Tofayel Ahmed', (SELECT desig_id FROM designation WHERE title = 'Assistant Professor'), (SELECT dept_id FROM department WHERE dept_name = 'Business Administration'), 'seed');
--#
INSERT INTO course (course_code, course_title) VALUES ('GED 215', 'Industrial Management & Financial Accounting');
--#
INSERT INTO teacher_course (teacher_id, course_id) VALUES ((SELECT t.teacher_id FROM teacher t JOIN department d ON d.dept_id = t.dept_id WHERE t.name = 'Dr.Tofayel Ahmed' AND d.dept_name = 'Business Administration'), (SELECT course_id FROM course WHERE course_code = 'GED 215'));
--#
INSERT INTO teacher (name, desig_id, dept_id, source) VALUES ('Rishad Amin Pulok', (SELECT desig_id FROM designation WHERE title = 'Senior Lecturer'), (SELECT dept_id FROM department WHERE dept_name = 'CSE'), 'seed');
--#
INSERT INTO course (course_code, course_title) VALUES ('CSE 232', 'Algorithm Design & Analysis');
--#
INSERT INTO teacher_course (teacher_id, course_id) VALUES ((SELECT t.teacher_id FROM teacher t JOIN department d ON d.dept_id = t.dept_id WHERE t.name = 'Rishad Amin Pulok' AND d.dept_name = 'CSE'), (SELECT course_id FROM course WHERE course_code = 'CSE 232'));
--#
INSERT INTO teacher (name, desig_id, dept_id, source) VALUES ('Golam Mostofa Naeem', (SELECT desig_id FROM designation WHERE title = 'Lecturer'), (SELECT dept_id FROM department WHERE dept_name = 'CSE'), 'seed');
--#
INSERT INTO course (course_code, course_title) VALUES ('CSE 221+222', 'Object Oriented Program');
--#
INSERT INTO teacher_course (teacher_id, course_id) VALUES ((SELECT t.teacher_id FROM teacher t JOIN department d ON d.dept_id = t.dept_id WHERE t.name = 'Golam Mostofa Naeem' AND d.dept_name = 'CSE'), (SELECT course_id FROM course WHERE course_code = 'CSE 221+222'));
--#
INSERT INTO teacher (name, desig_id, dept_id, source) VALUES ('Md.Tawsifur Rahman', (SELECT desig_id FROM designation WHERE title = 'Lecturer'), (SELECT dept_id FROM department WHERE dept_name = 'EEE'), 'seed');
--#
INSERT INTO course (course_code, course_title) VALUES ('CSE 212', 'Digital Logic Design Lab');
--#
INSERT INTO teacher_course (teacher_id, course_id) VALUES ((SELECT t.teacher_id FROM teacher t JOIN department d ON d.dept_id = t.dept_id WHERE t.name = 'Md.Tawsifur Rahman' AND d.dept_name = 'EEE'), (SELECT course_id FROM course WHERE course_code = 'CSE 212'));
--#
INSERT INTO course (course_code, course_title) VALUES ('CSE 211', 'Digital Logic Design');
--#
INSERT INTO teacher_course (teacher_id, course_id) VALUES ((SELECT t.teacher_id FROM teacher t JOIN department d ON d.dept_id = t.dept_id WHERE t.name = 'Md.Tawsifur Rahman' AND d.dept_name = 'EEE'), (SELECT course_id FROM course WHERE course_code = 'CSE 211'));
--#
INSERT INTO teacher (name, desig_id, dept_id, source) VALUES ('Salma Akhter', (SELECT desig_id FROM designation WHERE title = 'Lecturer'), (SELECT dept_id FROM department WHERE dept_name = 'CSE'), 'seed');
--#
INSERT INTO course (course_code, course_title) VALUES ('GED 201', 'Bangladesh Studies');
--#
INSERT INTO teacher_course (teacher_id, course_id) VALUES ((SELECT t.teacher_id FROM teacher t JOIN department d ON d.dept_id = t.dept_id WHERE t.name = 'Salma Akhter' AND d.dept_name = 'CSE'), (SELECT course_id FROM course WHERE course_code = 'GED 201'));
