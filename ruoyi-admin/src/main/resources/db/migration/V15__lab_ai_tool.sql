-- ============================================================
-- 预置实验室业务 AI 工具（builtin 类型，绑定到智能体后即可调用）
-- 对应 Java 类：com.ruoyi.ai.tool.LabTool
-- ============================================================
INSERT INTO agent_tool (tool_name, tool_type, code, clazz, description, parameters, create_time, update_time, create_by, update_by)
SELECT 'lab_tool', 'builtin', NULL, 'com.ruoyi.ai.tool.LabTool',
       '实验室设备借用与维修业务工具：设备状态查询、维修工单查询与创建、借用记录查询、低库存耗材查询',
       NULL, sysdate(), NULL, 'admin', ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM agent_tool WHERE clazz = 'com.ruoyi.ai.tool.LabTool');
