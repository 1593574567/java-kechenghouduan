-- 维修验收是实验室管理员的操作：
-- 回收申请人的 lab:repair:accept 权限，前端验收按钮和 AI 工具都会随之隐藏；
-- 实验室管理员（role_id=100）保留该权限，admin 角色通过通配权限拥有该操作。
DELETE FROM sys_role_menu
WHERE role_id = 101
  AND menu_id = 3038;
