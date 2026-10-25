import { createApp } from "vue";
import App from "./App.vue";
import ElementPlus from "element-plus";
import "element-plus/dist/index.css";
import router from "./router"; // 待会儿建了 router 文件夹后再引，如果是空的可能会报错
import { createPinia } from "pinia";

const app = createApp(App);

app.use(createPinia());
app.use(ElementPlus);
app.use(router);

app.mount("#app");
