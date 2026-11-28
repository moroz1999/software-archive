package com.archive.backend.comment.web;

import com.archive.backend.author.domain.AuthorId;
import com.archive.backend.comment.app.DeleteCommentCommand;
import com.archive.backend.comment.app.DeleteCommentHandler;
import com.archive.backend.comment.app.EditCommentCommand;
import com.archive.backend.comment.app.EditCommentHandler;
import com.archive.backend.comment.app.ListCommentsHandler;
import com.archive.backend.comment.app.ListCommentsQuery;
import com.archive.backend.comment.app.ListLatestCommentsHandler;
import com.archive.backend.comment.app.ListLatestCommentsQuery;
import com.archive.backend.comment.app.PostCommentCommand;
import com.archive.backend.comment.app.PostCommentHandler;
import com.archive.backend.comment.app.ReplyToCommentCommand;
import com.archive.backend.comment.app.ReplyToCommentHandler;
import com.archive.backend.comment.domain.CommentId;
import com.archive.backend.comment.domain.CommentTarget;
import com.archive.backend.comment.web.dto.CommentCreatedDto;
import com.archive.backend.comment.web.dto.CommentDto;
import com.archive.backend.comment.web.dto.CommentRequestDto;
import com.archive.backend.comment.web.dto.LatestCommentDto;
import com.archive.backend.comment.web.mapper.CommentWebMapper;
import com.archive.backend.group.domain.GroupId;
import com.archive.backend.label.domain.LabelId;
import com.archive.backend.software.domain.ReleaseId;
import com.archive.backend.software.domain.SoftwareId;
import com.archive.backend.user.domain.Actor;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The discussions of the archive (docs/features/comments.md#rest). */
@RestController
@RequiredArgsConstructor
public class CommentController {

    private final ListCommentsHandler listHandler;
    private final ListLatestCommentsHandler latestHandler;
    private final PostCommentHandler postHandler;
    private final ReplyToCommentHandler replyHandler;
    private final EditCommentHandler editHandler;
    private final DeleteCommentHandler deleteHandler;
    private final CommentWebMapper webMapper;

    @GetMapping("/api/software/{id}/comments")
    public List<CommentDto> ofSoftware(Actor actor, @PathVariable UUID id) {
        return thread(actor, CommentTarget.of(new SoftwareId(id)));
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/software/{id}/comments")
    public ResponseEntity<CommentCreatedDto> postOnSoftware(
            Actor actor, @PathVariable UUID id, @RequestBody CommentRequestDto request) {
        return post(actor, CommentTarget.of(new SoftwareId(id)), request);
    }

    @GetMapping("/api/releases/{id}/comments")
    public List<CommentDto> ofRelease(Actor actor, @PathVariable UUID id) {
        return thread(actor, CommentTarget.of(new ReleaseId(id)));
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/releases/{id}/comments")
    public ResponseEntity<CommentCreatedDto> postOnRelease(
            Actor actor, @PathVariable UUID id, @RequestBody CommentRequestDto request) {
        return post(actor, CommentTarget.of(new ReleaseId(id)), request);
    }

    @GetMapping("/api/authors/{id}/comments")
    public List<CommentDto> ofAuthor(Actor actor, @PathVariable UUID id) {
        return thread(actor, CommentTarget.of(new AuthorId(id)));
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/authors/{id}/comments")
    public ResponseEntity<CommentCreatedDto> postOnAuthor(
            Actor actor, @PathVariable UUID id, @RequestBody CommentRequestDto request) {
        return post(actor, CommentTarget.of(new AuthorId(id)), request);
    }

    @GetMapping("/api/groups/{id}/comments")
    public List<CommentDto> ofGroup(Actor actor, @PathVariable UUID id) {
        return thread(actor, CommentTarget.of(new GroupId(id)));
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/groups/{id}/comments")
    public ResponseEntity<CommentCreatedDto> postOnGroup(
            Actor actor, @PathVariable UUID id, @RequestBody CommentRequestDto request) {
        return post(actor, CommentTarget.of(new GroupId(id)), request);
    }

    @GetMapping("/api/labels/{id}/comments")
    public List<CommentDto> ofLabel(Actor actor, @PathVariable UUID id) {
        return thread(actor, CommentTarget.of(new LabelId(id)));
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/labels/{id}/comments")
    public ResponseEntity<CommentCreatedDto> postOnLabel(
            Actor actor, @PathVariable UUID id, @RequestBody CommentRequestDto request) {
        return post(actor, CommentTarget.of(new LabelId(id)), request);
    }

    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/api/comments/{id}/replies")
    public ResponseEntity<CommentCreatedDto> reply(
            Actor actor, @PathVariable UUID id, @RequestBody CommentRequestDto request) {
        return created(
                replyHandler.handle(new ReplyToCommentCommand(actor, new CommentId(id), webMapper.toText(request))));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/comments/{id}")
    public void edit(Actor actor, @PathVariable UUID id, @RequestBody CommentRequestDto request) {
        editHandler.handle(new EditCommentCommand(actor, new CommentId(id), webMapper.toText(request)));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/comments/{id}")
    public void delete(Actor actor, @PathVariable UUID id) {
        deleteHandler.handle(new DeleteCommentCommand(actor, new CommentId(id)));
    }

    @GetMapping("/api/comments")
    public Page<LatestCommentDto> latest(@PageableDefault(size = ListLatestCommentsQuery.PAGE_SIZE) Pageable pageable) {
        return latestHandler.handle(new ListLatestCommentsQuery(pageable)).map(webMapper::toLatest);
    }

    private List<CommentDto> thread(Actor actor, CommentTarget target) {
        return listHandler.handle(new ListCommentsQuery(actor, target)).stream()
                .map(webMapper::toComment)
                .toList();
    }

    private ResponseEntity<CommentCreatedDto> post(Actor actor, CommentTarget target, CommentRequestDto request) {
        return created(postHandler.handle(new PostCommentCommand(actor, target, webMapper.toText(request))));
    }

    private static ResponseEntity<CommentCreatedDto> created(CommentId id) {
        return ResponseEntity.created(URI.create("/api/comments/" + id.value()))
                .body(new CommentCreatedDto(id.value()));
    }
}
