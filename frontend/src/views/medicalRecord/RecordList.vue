<template>
  <div>
    <h2>病历列表</h2>
    <el-button type="primary" @click="fetchData" style="margin-bottom: 20px">
      获取病历数据
    </el-button>

    <el-table :data="tableData" border style="width: 100%">
      <el-table-column prop="id" label="病历ID" width="100" />
      <el-table-column prop="diagnosis" label="诊断" />
      <el-table-column prop="symptoms" label="症状" />
      <el-table-column prop="prescription" label="处方" />
      <el-table-column prop="visitTime" label="就诊时间" width="180" />
      <!-- 修改：操作按钮 -->
      <el-table-column label="操作" width="120">
        <template #default="scope">
          <el-button
            type="warning"
            size="small"
            :disabled="scope.row.archiveStatus === 1"
            @click="handleArchive(scope.row.id)"
          >
            {{ scope.row.archiveStatus === 1 ? "已归档" : "归档" }}
          </el-button>
        </template>
      </el-table-column>
      <!-- 新增：展示归档状态 -->
      <el-table-column label="归档状态" width="120">
        <template #default="scope">
          <el-tag :type="scope.row.archiveStatus === 1 ? 'success' : 'info'">
            {{ scope.row.archiveStatus === 1 ? "已归档" : "未归档" }}
          </el-tag>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref } from "vue";
import request from "../../utils/request"; // 引入你封装好的 Axios
import { ElMessage } from "element-plus";

const tableData = ref([]);

const fetchData = async () => {
  try {
    // 调用你写的后端接口，注意我们用的是 request.get
    const res = await request.get("/medicalRecord/list");
    console.log("后端返回的数据：", res);
    // 判断如果后端返回了数组，就赋值给表格
    tableData.value = res || [];
    ElMessage.success("获取数据成功");
  } catch (error) {
    console.error("请求失败", error);
  }
};
const handleArchive = async (id) => {
  try {
    await request.put(`/medicalRecord/archive/${id}`);
    ElMessage.success("归档成功");
    fetchData(); // 这一句必须有，用来刷新页面
  } catch (error) {
    console.error("归档失败", error);
  }
};
</script>
