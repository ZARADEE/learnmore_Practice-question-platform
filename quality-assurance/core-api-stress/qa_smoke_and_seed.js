const BASE_URL = process.env.QA_BASE_URL || 'http://localhost:8080'
const ADMIN_USERNAME = process.env.QA_ADMIN_USERNAME || 'admin'
const ADMIN_PASSWORD = process.env.QA_ADMIN_PASSWORD || '123456'
const STUDENT_USERNAME = process.env.QA_STUDENT_USERNAME || 'student'
const STUDENT_PASSWORD = process.env.QA_STUDENT_PASSWORD || '12345678'
const QA_COURSE_NAME = process.env.QA_COURSE_NAME || 'QA Core Flow Course'
const QA_COURSE_CODE = process.env.QA_COURSE_CODE || 'QA101'

async function requestJson(path, options = {}) {
  const mergedHeaders = {
    'Content-Type': 'application/json',
    ...(options.headers || {}),
  }

  const response = await fetch(`${BASE_URL}${path}`, {
    ...options,
    headers: mergedHeaders,
  })

  let payload = null
  try {
    payload = await response.json()
  } catch (error) {
    payload = null
  }

  if (!response.ok) {
    const message = payload?.message || `${response.status} ${response.statusText}`
    throw new Error(`${options.method || 'GET'} ${path} failed: ${message}`)
  }

  if (payload?.code !== 200) {
    throw new Error(`${options.method || 'GET'} ${path} business failed: ${payload?.message || 'unknown error'}`)
  }

  return payload.data
}

async function login(username, password) {
  const data = await requestJson('/api/auth/login', {
    method: 'POST',
    body: JSON.stringify({ username, password }),
  })
  return data.accessToken
}

function authHeader(token) {
  return { Authorization: `Bearer ${token}` }
}

async function listCourses(token) {
  return requestJson('/api/courses', { headers: authHeader(token) })
}

async function createCourse(token, name, code) {
  return requestJson('/api/courses', {
    method: 'POST',
    headers: authHeader(token),
    body: JSON.stringify({
      name,
      code,
      description: 'QA generated course for smoke and load tests',
      status: 'ACTIVE',
    }),
  })
}

async function listQuestions(token, courseId) {
  const query = new URLSearchParams({ courseId })
  return requestJson(`/api/admin/questions?${query.toString()}`, {
    headers: authHeader(token),
  })
}

async function createQuestion(token, payload) {
  return requestJson('/api/admin/questions', {
    method: 'POST',
    headers: authHeader(token),
    body: JSON.stringify(payload),
  })
}

async function createExam(token, payload) {
  return requestJson('/api/exams', {
    method: 'POST',
    headers: authHeader(token),
    body: JSON.stringify(payload),
  })
}

async function publishExam(token, examId) {
  return requestJson(`/api/exams/${examId}/publish`, {
    method: 'PUT',
    headers: authHeader(token),
  })
}

async function listStudentExams(token) {
  return requestJson('/api/exams/student/available', {
    headers: authHeader(token),
  })
}

async function getStudentExam(token, examId) {
  return requestJson(`/api/exams/student/${examId}`, {
    headers: authHeader(token),
  })
}

async function submitExam(token, payload) {
  return requestJson('/api/exams/submit', {
    method: 'POST',
    headers: authHeader(token),
    body: JSON.stringify(payload),
  })
}

async function getPracticeProgress(token, courseId) {
  const query = new URLSearchParams({ courseId })
  return requestJson(`/api/practice/progress?${query.toString()}`, {
    headers: authHeader(token),
  })
}

async function getNextQuestion(token, courseId) {
  const query = new URLSearchParams({ courseId })
  return requestJson(`/api/practice/next?${query.toString()}`, {
    headers: authHeader(token),
  })
}

async function submitPractice(token, payload) {
  return requestJson('/api/practice/submit', {
    method: 'POST',
    headers: authHeader(token),
    body: JSON.stringify(payload),
  })
}

async function getAnalysis(token, examId) {
  return requestJson(`/api/analytics/exam/${examId}/analysis`, {
    headers: authHeader(token),
  })
}

async function ensureQaCourse(adminToken) {
  const courses = await listCourses(adminToken)
  let course = courses.find((item) => item.name === QA_COURSE_NAME || item.code === QA_COURSE_CODE)
  if (!course) {
    course = await createCourse(adminToken, QA_COURSE_NAME, QA_COURSE_CODE)
  }
  return course
}

async function ensureQaQuestions(adminToken, courseId) {
  const existing = await listQuestions(adminToken, courseId)
  if (existing.length >= 4) {
    return existing
  }

  const qaQuestions = [
    {
      courseId,
      type: 'SINGLE_CHOICE',
      difficulty: 'EASY',
      score: 5,
      content: 'QA: HTTP 默认成功状态码是？',
      options: [
        { key: 'A', content: '200' },
        { key: 'B', content: '404' },
        { key: 'C', content: '500' },
        { key: 'D', content: '3020' },
      ],
      answer: 'A',
      answerAnalysis: '200 表示请求成功。',
      tags: ['QA', 'HTTP'],
    },
    {
      courseId,
      type: 'SINGLE_CHOICE',
      difficulty: 'MEDIUM',
      score: 5,
      content: 'QA: Redis 更适合承担以下哪类职责？',
      options: [
        { key: 'A', content: '对象关系映射' },
        { key: 'B', content: '缓存与排行榜' },
        { key: 'C', content: '桌面绘图' },
        { key: 'D', content: '压缩视频' },
      ],
      answer: 'B',
      answerAnalysis: 'Redis 在本项目中主要用于缓存、排行榜和限流。',
      tags: ['QA', 'Redis'],
    },
    {
      courseId,
      type: 'SHORT_ANSWER',
      difficulty: 'MEDIUM',
      score: 10,
      content: 'QA: 简述 JWT 在本项目中的作用。',
      options: [],
      answer: '用于无状态认证授权',
      answerAnalysis: 'JWT 用于承载用户身份信息，支持无状态认证。',
      tags: ['QA', 'JWT'],
    },
    {
      courseId,
      type: 'SHORT_ANSWER',
      difficulty: 'HARD',
      score: 10,
      content: 'QA: 说明为什么考试提交接口需要防重复提交。',
      options: [],
      answer: '避免重复交卷和重复计分',
      answerAnalysis: '重复提交会导致成绩污染与并发一致性问题。',
      tags: ['QA', 'Exam'],
    },
  ]

  for (const question of qaQuestions) {
    const exists = existing.find((item) => item.content === question.content)
    if (!exists) {
      await createQuestion(adminToken, question)
    }
  }

  return listQuestions(adminToken, courseId)
}

function answerForQuestion(question) {
  if (question.type === 'SHORT_ANSWER') {
    return question.answer || '用于无状态认证授权'
  }
  return question.answer
}

async function ensurePublishedQaExam(adminToken, courseId) {
  const exam = await createExam(adminToken, {
    name: `QA Smoke Exam ${Date.now()}`,
    courseId,
    duration: 30,
    sections: [
      { type: 'SINGLE_CHOICE', count: 2, scorePerQuestion: 5 },
      { type: 'SHORT_ANSWER', count: 2, scorePerQuestion: 10 },
    ],
  })
  return publishExam(adminToken, exam.id)
}

async function main() {
  console.log(`[QA] base url: ${BASE_URL}`)
  const adminToken = await login(ADMIN_USERNAME, ADMIN_PASSWORD)
  const studentToken = await login(STUDENT_USERNAME, STUDENT_PASSWORD)

  console.log('[QA] admin/student login passed')

  const qaCourse = await ensureQaCourse(adminToken)
  const qaQuestions = await ensureQaQuestions(adminToken, qaCourse.id)
  console.log(`[QA] course ready: ${qaCourse.id}, questions: ${qaQuestions.length}`)

  const progressBefore = await getPracticeProgress(studentToken, qaCourse.id)
  console.log(`[QA] progress before: attempted=${progressBefore.totalAttempted}, correct=${progressBefore.totalCorrect}`)

  const nextQuestion = await getNextQuestion(studentToken, qaCourse.id)
  const practiceResult = await submitPractice(studentToken, {
    courseId: qaCourse.id,
    questionId: nextQuestion.id,
    answer: answerForQuestion(nextQuestion),
    mode: 'SEQUENTIAL',
  })
  console.log(`[QA] practice submit passed: correct=${practiceResult.isCorrect}`)

  const publishedExam = await ensurePublishedQaExam(adminToken, qaCourse.id)
  console.log(`[QA] exam published: ${publishedExam.id}`)

  const studentExams = await listStudentExams(studentToken)
  const targetExam = studentExams.find((item) => item.id === publishedExam.id)
  if (!targetExam) {
    throw new Error('Published QA exam is not visible to student')
  }

  const examDetail = await getStudentExam(studentToken, publishedExam.id)
  const answers = {}
  for (const question of examDetail.questions) {
    answers[question.questionId] = answerForQuestion(question)
  }
  const examSubmitResult = await submitExam(studentToken, {
    examId: publishedExam.id,
    answers,
  })
  console.log(`[QA] exam submit passed: status=${examSubmitResult.status}, score=${examSubmitResult.score}`)

  const analysis = await getAnalysis(adminToken, publishedExam.id)
  console.log(
    `[QA] analysis passed: average=${analysis.averageScore}, graded=${analysis.gradedCount}, questions=${analysis.questionAnalyses.length}`,
  )

  console.log('[QA] smoke flow completed successfully')
}

main().catch((error) => {
  console.error('[QA] smoke flow failed')
  console.error(error)
  process.exit(1)
})
