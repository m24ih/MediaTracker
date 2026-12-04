import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { CommentNode } from '../../core/models';

/**
 * Recursive standalone component that renders a LTree comment hierarchy.
 *
 * Each instance renders its own `comments` list and, for any node that has
 * children, re-renders itself recursively. Angular's Change Detection handles
 * this efficiently because each recursive call is a separate component instance
 * operating on a sub-array reference — no full-tree re-renders on partial updates.
 *
 * Uses Angular 17+ built-in control flow (@for / @if) instead of *ngFor / *ngIf
 * directives for better tree-shaking and template type safety.
 */
@Component({
  selector: 'app-comment-tree',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './comment-tree.component.html',
  styleUrl: './comment-tree.component.scss'
})
export class CommentTreeComponent {
  @Input() comments: CommentNode[] = [];
}
