package com.ruoyi.vlstream.pro.iot.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ruoyi.vlstream.pro.iot.entity.IotScheduleTask;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface IotScheduleTaskMapper extends BaseMapper<IotScheduleTask> {

    @InterceptorIgnore(tenantLine = "true")
    @Select("SELECT * FROM iot_schedule_task WHERE enabled = 1 AND del_flag = '0'")
    List<IotScheduleTask> selectEnabledTasksUnscoped();
}
