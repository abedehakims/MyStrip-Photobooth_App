package com.abdul.mystrip.backend

import kotlinx.coroutines.flow.Flow

class StripProjectRepository(private val stripProjectDao: StripProjectDao) {
    // 1. Take All data (Flow will automatically flow the latest data)
    val allProjects: Flow<List<StripProject>> = stripProjectDao.getAllProjects()

    // 2. Save new project (run on the thread background)
    suspend fun insert(project: StripProject) {
        stripProjectDao.insertProject(project)
    }

    // 3. Delete Project
    suspend fun delete(project: StripProject) {
        stripProjectDao.deleteProject(project)
    }

    // 4. Update Project
    suspend fun update(project: StripProject) {
        stripProjectDao.update(project)
    }
}