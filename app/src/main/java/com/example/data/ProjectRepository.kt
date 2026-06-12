package com.example.data

import kotlinx.coroutines.flow.Flow

class ProjectRepository(private val projectDao: ProjectDao) {
    val allProjects: Flow<List<ProjectEntity>> = projectDao.getAllProjectsFlow()

    suspend fun getProjectById(id: Long): ProjectEntity? = projectDao.getProjectById(id)

    suspend fun insertProject(project: ProjectEntity): Long = projectDao.insertProject(project)

    suspend fun updateProject(project: ProjectEntity) = projectDao.updateProject(project)

    suspend fun deleteProject(id: Long) {
        projectDao.deleteCharactersForProject(id)
        projectDao.deleteProjectById(id)
    }

    fun getCharactersForProjectFlow(projectId: Long): Flow<List<CharacterEntity>> =
        projectDao.getCharactersForProjectFlow(projectId)

    suspend fun getCharactersForProject(projectId: Long): List<CharacterEntity> =
         projectDao.getCharactersForProject(projectId)

    suspend fun saveCharacters(characters: List<CharacterEntity>) =
        projectDao.insertCharacters(characters)

    suspend fun clearCharacters(projectId: Long) =
        projectDao.deleteCharactersForProject(projectId)
}
