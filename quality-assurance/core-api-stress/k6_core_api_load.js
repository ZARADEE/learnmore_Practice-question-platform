import http from 'k6/http'
import { check, group, sleep } from 'k6'

export const options = {
  scenarios: {
    auth_and_practice: {
      executor: 'ramping-vus',
      startVUs: 1,
      stages: [
        { duration: '20s', target: 5 },
        { duration: '30s', target: 10 },
        { duration: '20s', target: 0 },
      ],
      gracefulRampDown: '5s',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.05'],
    http_req_duration: ['p(95)<1200'],
  },
}

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080'
const STUDENT_USERNAME = __ENV.STUDENT_USERNAME || 'student'
const STUDENT_PASSWORD = __ENV.STUDENT_PASSWORD || '12345678'
const ADMIN_USERNAME = __ENV.ADMIN_USERNAME || 'admin'
const ADMIN_PASSWORD = __ENV.ADMIN_PASSWORD || '123456'
const COURSE_ID = __ENV.COURSE_ID || ''

function postJson(path, payload, token) {
  return http.post(`${BASE_URL}${path}`, JSON.stringify(payload), {
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
  })
}

function getJson(path, token) {
  return http.get(`${BASE_URL}${path}`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  })
}

function unwrap(response, label) {
  const ok = check(response, {
    [`${label} status 200`]: (r) => r.status === 200,
  })
  if (!ok) {
    return null
  }

  const body = response.json()
  check(body, {
    [`${label} business code 200`]: (data) => data && data.code === 200,
  })
  return body?.data || null
}

export function setup() {
  const adminLogin = postJson('/api/auth/login', {
    username: ADMIN_USERNAME,
    password: ADMIN_PASSWORD,
  })
  const studentLogin = postJson('/api/auth/login', {
    username: STUDENT_USERNAME,
    password: STUDENT_PASSWORD,
  })

  const adminToken = unwrap(adminLogin, 'admin login')?.accessToken
  const studentToken = unwrap(studentLogin, 'student login')?.accessToken

  let courseId = COURSE_ID
  if (!courseId && studentToken) {
    const courses = unwrap(getJson('/api/courses', studentToken), 'list courses')
    courseId = courses?.[0]?.id || ''
  }

  return { adminToken, studentToken, courseId }
}

export default function (data) {
  const { studentToken, courseId } = data
  if (!studentToken || !courseId) {
    sleep(1)
    return
  }

  group('practice core flow', () => {
    const progressRes = getJson(`/api/practice/progress?courseId=${encodeURIComponent(courseId)}`, studentToken)
    unwrap(progressRes, 'practice progress')

    const nextRes = getJson(`/api/practice/next?courseId=${encodeURIComponent(courseId)}`, studentToken)
    const nextQuestion = unwrap(nextRes, 'practice next')
    if (!nextQuestion) {
      return
    }

    const answer =
      nextQuestion.type === 'SHORT_ANSWER'
        ? nextQuestion.answer || '用于无状态认证授权'
        : nextQuestion.answer

    const submitRes = postJson(
      '/api/practice/submit',
      {
        courseId,
        questionId: nextQuestion.id,
        answer,
        mode: 'SEQUENTIAL',
      },
      studentToken,
    )
    unwrap(submitRes, 'practice submit')
  })

  group('student dashboards', () => {
    unwrap(getJson('/api/analytics/my-scores', studentToken), 'my scores')
    unwrap(getJson('/api/analytics/student/report', studentToken), 'student report')
    unwrap(getJson('/api/analytics/rankings/practice?limit=5', studentToken), 'practice ranking')
  })

  sleep(1)
}
