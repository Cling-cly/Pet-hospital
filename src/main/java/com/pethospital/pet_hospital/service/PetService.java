package com.pethospital.pet_hospital.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.pethospital.pet_hospital.entity.Pet;
import com.pethospital.pet_hospital.mapper.PetMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Service
public class PetService {

    @Autowired
    private PetMapper petMapper;

    // 添加宠物
    public boolean addPet(Pet pet) {
        pet.setCreateTime(new Date());
        return petMapper.insert(pet) > 0;
    }

    // 查询某个主人的所有宠物
    public List<Pet> getPetsByOwnerId(Long ownerId) {
        QueryWrapper<Pet> query = new QueryWrapper<>();
        query.eq("owner_id", ownerId);
        return petMapper.selectList(query);
    }

    // 删除宠物
    public boolean deletePet(Long id, Long ownerId) {
        QueryWrapper<Pet> query = new QueryWrapper<>();
        query.eq("id", id).eq("owner_id", ownerId); // 只能删自己的
        return petMapper.delete(query) > 0;
    }

    // 修改宠物档案（只能改自己的）
    public boolean updatePet(Pet pet, Long ownerId) {
        QueryWrapper<Pet> query = new QueryWrapper<>();
        query.eq("id", pet.getId()).eq("owner_id", ownerId);
        Pet dbPet = petMapper.selectOne(query);
        if (dbPet == null) return false; // 不存在或不是自己的宠物

        dbPet.setName(pet.getName());
        dbPet.setSpecies(pet.getSpecies());
        dbPet.setBreed(pet.getBreed());
        dbPet.setAge(pet.getAge());
        dbPet.setGender(pet.getGender());
        dbPet.setAllergy(pet.getAllergy());
        dbPet.setWeight(pet.getWeight());
        return petMapper.updateById(dbPet) > 0;
    }
}