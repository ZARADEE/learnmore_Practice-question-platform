// MongoDB 初始化脚本
db = db.getSiblingDB('quiz_db')

// 创建索引
db.users.createIndex({ username: 1 }, { unique: true });
db.users.createIndex({ email: 1 }, { unique: true });

db.questions.createIndex({ courseId: 1, difficulty: 1, status: 1 });
db.questions.createIndex({ tags: 1 });
db.questions.createIndex({ type: 1, difficulty: 1 });
db.questions.createIndex({ courseId: 1, chapter: 1, difficulty: 1 });

db.exam_results.createIndex({ examId: 1, studentId: 1 }, { unique: true });
db.exam_results.createIndex({ studentId: 1, status: 1 });
db.exam_results.createIndex({ examId: 1 });

db.score_records.createIndex({ userId: 1, submittedAt: -1 });

db.practice_progress.createIndex({ studentId: 1, courseId: 1 }, { unique: true });

print("MongoDB indexes created successfully");
