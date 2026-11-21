package com.pethospital.pet_hospital.controller;

import com.pethospital.pet_hospital.common.Result;
import com.pethospital.pet_hospital.entity.Pet;
import com.pethospital.pet_hospital.service.PetService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/pet")
public class PetController {

    @Autowired
    private PetService petService;

    // 获取当前登录主人的宠物列表
    @GetMapping("/list")
    public Result<List<Pet>> list(HttpSession session) {
        Long ownerId = (Long) session.getAttribute("userId");
        if (ownerId == null) return Result.error("请先登录");
        
        List<Pet> pets = petService.getPetsByOwnerId(ownerId);
        return Result.success(pets);
    }

    // 添加宠物
    @PostMapping("/add")
    public Result<String> add(@RequestBody Pet pet, HttpSession session) {
        Long ownerId = (Long) session.getAttribute("userId");
        if (ownerId == null) return Result.error("请先登录");

        String rangeMsg = checkRange(pet);
        if (rangeMsg != null) return Result.error(rangeMsg);

        pet.setOwnerId(ownerId);
        boolean success = petService.addPet(pet);
        return success ? Result.success("添加成功") : Result.error("添加失败");
    }

    // 删除宠物
    @GetMapping("/delete/{id}")
    public Result<String> delete(@PathVariable Long id, HttpSession session) {
        Long ownerId = (Long) session.getAttribute("userId");
        if (ownerId == null) return Result.error("请先登录");

        boolean success = petService.deletePet(id, ownerId);
        return success ? Result.success("删除成功") : Result.error("删除失败");
    }

    // 修改宠物档案（只能改自己的）
    @PostMapping("/update")
    public Result<String> update(@RequestBody Pet pet, HttpSession session) {
        Long ownerId = (Long) session.getAttribute("userId");
        if (ownerId == null) return Result.error("请先登录");

        if (pet.getId() == null) return Result.error("缺少宠物ID");
        if (pet.getName() == null || pet.getName().trim().isEmpty()) return Result.error("宠物名字不能为空");

        String rangeMsg = checkRange(pet);
        if (rangeMsg != null) return Result.error(rangeMsg);

        boolean success = petService.updatePet(pet, ownerId);
        return success ? Result.success("修改成功") : Result.error("修改失败：宠物不存在或不是你的宠物");
    }

    private String checkRange(Pet pet) {
        if (pet.getAge() != null && pet.getAge() < 0) {
            return "年龄不能为负数";
        }
        if (pet.getWeight() != null && pet.getWeight().compareTo(BigDecimal.ZERO) < 0) {
            return "体重不能为负数";
        }
        return null;
    }
}