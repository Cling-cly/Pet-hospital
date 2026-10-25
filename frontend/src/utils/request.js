import axios from "axios";
import { ElMessage } from "element-plus";

const service = axios.create({
  baseURL: "http://localhost:9999", // 你的后端地址
  timeout: 10000,
  withCredentials: true, // 你们后端用 Session 登录，必须带上这个才能跨域传 Cookie
});

// 请求拦截器
service.interceptors.request.use(
  (config) => {
    return config;
  },
  (error) => {
    return Promise.reject(error);
  },
);

// 响应拦截器
service.interceptors.response.use(
  (response) => {
    const res = response.data;
    // 按照你们组长写的 Result 类，code 为 200 是成功
    if (res.code === 200) {
      return res.data;
    } else {
      ElMessage.error(res.msg || "请求失败");
      return Promise.reject(new Error(res.msg || "Error"));
    }
  },
  (error) => {
    ElMessage.error(error.message || "网络连接失败");
    return Promise.reject(error);
  },
);

export default service;
