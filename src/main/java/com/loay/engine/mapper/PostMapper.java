package com.loay.engine.mapper;

import com.loay.engine.dto.request.CreatePostRequest;
import com.loay.engine.dto.request.UpdatePostRequest;
import com.loay.engine.dto.response.MyPostResponse;
import com.loay.engine.dto.response.PostDetailResponse;
import com.loay.engine.dto.response.PostSummaryResponse;
import com.loay.engine.entity.Post;
import com.loay.engine.entity.Tag;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.ReportingPolicy;

import java.util.List;

@Mapper(unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface PostMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "status", defaultValue = "DRAFT")
    @Mapping(target = "tags", ignore = true)
    @Mapping(target = "likeCount", ignore = true)
    @Mapping(target = "publishedAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Post toEntity(CreatePostRequest request);

    @Mapping(target = "authorId", source = "user.id")
    @Mapping(target = "authorUsername", source = "user.username")
    PostDetailResponse toResponse(Post post);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "user", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "tags", ignore = true)
    @Mapping(target = "likeCount", ignore = true)
    @Mapping(target = "publishedAt", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updatePost(UpdatePostRequest dto, @MappingTarget Post post);


    @Mapping(target = "authorId", source = "user.id")
    @Mapping(target = "authorUsername", source = "user.username")
    PostSummaryResponse toSummaryResponse(Post post);
    List<PostSummaryResponse> toSummaryResponseList(List<Post> posts);

    MyPostResponse toMyPostResponse(Post post);


    default String toTagName(Tag tag) {
        return tag.getName();
    }
}
